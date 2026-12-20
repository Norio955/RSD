
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Counter, Rate, Trend } from 'k6/metrics';

const BASE_URL = __ENV.API_URL || 'http://localhost:8080';
const SMOKE = __ENV.SMOKE === 'true';

const headers = {
    'Content-Type': 'application/json',
};

const apiErrors = new Rate('sharding_api_errors');
const readOperations = new Counter('read_operations');
const writeOperations = new Counter('write_operations');
const scatterGatherDuration = new Trend('scatter_gather_duration', true);

export const options = {
    scenarios: SMOKE
        ? {
            readers: {
                executor: 'constant-vus',
                exec: 'readPath',
                vus: 4,
                duration: '30s',
            },
            writers: {
                executor: 'constant-vus',
                exec: 'writePath',
                vus: 1,
                duration: '30s',
            },
        }
        : {
            readers: {
                executor: 'ramping-vus',
                exec: 'readPath',
                startVUs: 0,
                stages: [
                    { duration: '2m', target: 60 },
                    { duration: '8m', target: 60 },
                    { duration: '2m', target: 0 },
                ],
                gracefulRampDown: '30s',
            },
            writers: {
                executor: 'ramping-vus',
                exec: 'writePath',
                startVUs: 0,
                startTime: '30s',
                stages: [
                    { duration: '2m', target: 15 },
                    { duration: '8m', target: 15 },
                    { duration: '2m', target: 0 },
                ],
                gracefulRampDown: '30s',
            },
        },

    thresholds: {
        http_req_failed: ['rate<0.01'],
        checks: ['rate>0.95'],
        sharding_api_errors: ['rate<0.01'],
        'http_req_duration{type:read}': ['p(95)<500', 'p(99)<1000'],
        'http_req_duration{type:write}': ['p(95)<1000', 'p(99)<2000'],
        scatter_gather_duration: ['p(95)<1000'],
    },
};

function apiRequest(method, path, body, type, expectedStatus, operation) {
    const params = {
        headers,
        tags: {
            type,
            name: operation,
        },
        responseCallback: http.expectedStatuses(expectedStatus),
    };

    const response = http.request(
        method,
        BASE_URL + path,
        body === null ? null : JSON.stringify(body),
        params
    );

    const ok = check(response, {
        'HTTP status matches expected': (r) =>
            r.status === expectedStatus,
    });

    apiErrors.add(!ok);

    if (type === 'read') {
        readOperations.add(1);
    } else {
        writeOperations.add(1);
    }

    return ok ? response : null;
}

function parseJson(response) {
    if (!response) return null;

    try {
        return response.json();
    } catch (e) {
        apiErrors.add(true);
        return null;
    }
}

function createPlan(title) {
    const response = apiRequest(
        'POST',
        '/api/travel-plans',
        {
            title,
            description: 'Read-heavy sharding load test',
            budget: 500,
            currency: 'USD',
            is_public: true,
        },
        'write',
        201,
        'POST travel plan'
    );

    const plan = parseJson(response);

    if (!plan || !plan.id || plan.version !== 0) {
        apiErrors.add(true);
        return null;
    }

    return plan;
}

function deletePlan(id) {
    return apiRequest(
        'DELETE',
        '/api/travel-plans/' + id,
        null,
        'write',
        204,
        'DELETE travel plan'
    ) !== null;
}

function getPlan(id) {
    const response = apiRequest(
        'GET',
        '/api/travel-plans/' + id,
        null,
        'read',
        200,
        'GET travel plan by ID'
    );

    return parseJson(response);
}

function getAllPlans() {
    const response = apiRequest(
        'GET',
        '/api/travel-plans',
        null,
        'read',
        200,
        'GET all travel plans'
    );

    if (!response) return null;

    scatterGatherDuration.add(response.timings.duration);

    const plans = parseJson(response);

    if (!Array.isArray(plans)) {
        apiErrors.add(true);
        return null;
    }

    return plans;
}

function addLocation(planId) {
    const response = apiRequest(
        'POST',
        '/api/travel-plans/' + planId + '/locations',
        {
            name: 'Sharding Test Location',
            budget: 100,
        },
        'write',
        201,
        'POST location'
    );

    return parseJson(response);
}

// =====================================================
// SETUP: Create 20 plans distributed across shards
// =====================================================

export function setup() {
    const ids = [];

    for (let i = 0; i < 20; i++) {
        const plan = createPlan('Read Heavy Seed ' + i);

        if (plan) {
            ids.push(plan.id);
        }
    }

    if (ids.length !== 20) {
        for (const id of ids) {
            deletePlan(id);
        }

        throw new Error('Setup failed: expected 20 seed plans');
    }

    console.log('Setup completed: 20 seed plans created');

    return { planIds: ids };
}

// =====================================================
// READ PATH: 80% of VUs
// =====================================================

export function readPath(data) {
    if (!data || !data.planIds || data.planIds.length === 0) {
        apiErrors.add(true);
        return;
    }

    const plans = getAllPlans();

    if (plans) {
        check(plans, {
            'scatter-gather returned seed plans': (list) =>
                data.planIds.every((id) =>
                    list.some((plan) => plan.id === id)
                ),
        });
    }

    sleep(0.5);

    const randomId = data.planIds[
        Math.floor(Math.random() * data.planIds.length)
        ];

    const plan = getPlan(randomId);

    if (plan) {
        check(plan, {
            'correct plan returned': (p) => p.id === randomId,
            'plan is public': (p) => p.is_public === true,
        });
    }

    sleep(0.5);
}

// =====================================================
// WRITE PATH: 20% of VUs
// =====================================================

export function writePath() {
    const plan = createPlan(
        'Read Heavy Writer ' + __VU + '-' + __ITER
    );

    if (!plan) {
        sleep(1);
        return;
    }

    try {
        const location = addLocation(plan.id);

        if (location) {
            check(location, {
                'location linked to correct plan': (l) =>
                    l.travel_plan_id === plan.id,
            });
        }

        const updated = apiRequest(
            'PUT',
            '/api/travel-plans/' + plan.id,
            {
                title: 'Updated Read Heavy Writer',
                version: plan.version,
            },
            'write',
            200,
            'PUT travel plan'
        );

        const updatedPlan = parseJson(updated);

        if (updatedPlan) {
            check(updatedPlan, {
                'version incremented': (p) =>
                    p.version === plan.version + 1,
            });
        }
    } finally {
        deletePlan(plan.id);
    }

    sleep(1);
}

// =====================================================
// TEARDOWN: Delete 20 seed plans
// =====================================================

export function teardown(data) {
    let deleted = 0;

    if (data && data.planIds) {
        for (const id of data.planIds) {
            if (deletePlan(id)) {
                deleted++;
            }
        }
    }

    console.log('Seed cleanup: ' + deleted + '/20 plans deleted');
}