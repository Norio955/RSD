import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate } from 'k6/metrics';

const BASE_URL = __ENV.API_URL || 'http://localhost:8080';
const smoke = __ENV.SMOKE === 'true';

const jsonbErrors = new Rate('jsonb_errors');

export const options = {
    stages: smoke
        ? [{ duration: '20s', target: 2 }]
        : [
            { duration: '1m', target: 10 },
            { duration: '3m', target: 10 },
            { duration: '1m', target: 0 },
        ],

    thresholds: {
        http_req_failed: ['rate<0.01'],
        checks: ['rate>0.95'],
        jsonb_errors: ['rate<0.01'],
        'http_req_duration{type:read}': ['p(95)<600'],
        'http_req_duration{type:write}': ['p(95)<1200'],
    },
};

const headers = {
    headers: { 'Content-Type': 'application/json' },
};

function request(method, path, body, type, expectedStatus) {
    const response = http.request(
        method,
        `${BASE_URL}${path}`,
        body === null ? null : JSON.stringify(body),
        {
            ...headers,
            tags: {
                type,
                name: `${method} ${path.replace(
                    /[0-9a-f]{8}-[0-9a-f-]{27,}/gi,
                    ':id'
                )}`,
            },
            responseCallback: http.expectedStatuses(expectedStatus),
        }
    );

    const ok = check(response, {
        'HTTP status is correct': (r) => r.status === expectedStatus,
    });

    jsonbErrors.add(!ok);

    return ok ? response : null;
}

function checkData(data, checks) {
    const ok = check(data, checks);
    jsonbErrors.add(!ok);
    return ok;
}

export default function () {
    let planId = null;

    try {
        // 1. Create travel plan
        const createdPlan = request(
            'POST',
            '/api/travel-plans',
            {
                title: `JSONB Load Test ${__VU}-${__ITER}`,
                description: 'Lab 8 JSONB performance testing',
            },
            'write',
            201
        );

        if (!createdPlan) return;

        const plan = createdPlan.json();
        planId = plan.id;

        if (!checkData(plan, {
            'plan has UUID': (p) => !!p.id,
            'plan version is 0': (p) => p.version === 0,
        })) return;
        sleep(1);

        // 2. Create location with JSONB attributes
        const createdLocation = request(
            'POST',
            `/api/travel-plans/${planId}/locations`,
            {
                name: 'JSONB Performance Location',
                address: 'Test Address',
                latitude: 50.45,
                longitude: 30.52,
                budget: 100,
                notes: 'Before update',
            },
            'write',
            201
        );

        if (!createdLocation) return;

        const location = createdLocation.json();
        const locationId = location.id;
        if (__VU === 1 && __ITER === 0) {
            console.log(
                `DEBUG: location=${locationId}, version=${location.version}, ` +
                `type=${typeof location.version}, budget=${location.budget}`
            );
        }

        if (!checkData(location, {
            'location has UUID': (l) => !!l.id,
            'location version is 0': (l) => l.version === 0,
            'location belongs to plan': (l) =>
                l.travel_plan_id === planId,
            'JSONB address returned': (l) =>
                l.address === 'Test Address',
            'JSONB budget returned': (l) =>
                l.budget === 100,
            'JSONB latitude returned': (l) =>
                l.latitude === 50.45,
            'JSONB longitude returned': (l) =>
                l.longitude === 30.52,
        })) return;

        // 3. Read location through parent plan
        const readPlan = request(
            'GET',
            `/api/travel-plans/${planId}`,
            null,
            'read',
            200
        );

        if (!readPlan) return;

        const planData = readPlan.json();
        const found = (planData.locations || [])
            .find((l) => l.id === locationId);

        if (!checkData(found, {
            'location found in plan': (l) => !!l,
            'JSONB notes preserved': (l) =>
                !!l && l.notes === 'Before update',
        })) return;

        // 4. Update JSONB fields with optimistic locking
        const updatedLocation = request(
            'PUT',
            `/api/travel-plans/${planId}/locations/${locationId}`,
            {
                name: 'JSONB Performance Location Updated',
                budget: 125.00,
                notes: 'After update',
                version: location.version,
            },
            'write',
            200
        );

        if (!updatedLocation) return;

        const updated = updatedLocation.json();

        if (!checkData(updated, {
            'version incremented by 1': (l) =>
                l.version === location.version + 1,
            'JSONB budget updated': (l) =>
                l.budget === 125,
            'JSONB notes updated': (l) =>
                l.notes === 'After update',
            'JSONB address preserved': (l) =>
                l.address === 'Test Address',
        })) return;

        // 5. Verify persisted state with another GET
        const verifiedPlan = request(
            'GET',
            `/api/travel-plans/${planId}`,
            null,
            'read',
            200
        );

        if (!verifiedPlan) return;

        const persisted = (verifiedPlan.json().locations || [])
            .find((l) => l.id === locationId);

        checkData(persisted, {
            'persisted version is 1': (l) =>
                !!l && l.version === 1,
            'persisted budget is 125': (l) =>
                !!l && l.budget === 125,
            'persisted notes updated': (l) =>
                !!l && l.notes === 'After update',
        });

    } finally {
        // 6. Cleanup, even if a previous check fails
        if (planId) {
            request(
                'DELETE',
                `/api/travel-plans/${planId}`,
                null,
                'write',
                204
            );
        }
    }

    sleep(0.5);
}