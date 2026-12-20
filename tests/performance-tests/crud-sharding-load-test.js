import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate } from 'k6/metrics';

const BASE_URL = __ENV.API_URL || 'http://localhost:8080';

const errors = new Rate('crud_errors');

const smoke = __ENV.SMOKE === 'true';

export const options = {
    stages: smoke
        ? [{ duration: '20s', target: 2 }]
        : [
            { duration: '2m', target: 50 },
            { duration: '5m', target: 50 },
            { duration: '2m', target: 0 },
        ],

    thresholds: {
        http_req_failed: ['rate<0.01'],
        checks: ['rate>0.95'],
        crud_errors: ['rate<0.01'],
        'http_req_duration{type:read}': ['p(95)<500', 'p(99)<1000'],
        'http_req_duration{type:write}': ['p(95)<1000', 'p(99)<2000'],
        http_req_duration: ['p(99)<2000'],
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
            tags: {type, name: `${method} ${path.replace(/[0-9a-f]{8}-[0-9a-f-]{27,}/gi, ':id')}`},
            responseCallback: http.expectedStatuses(expectedStatus),
        }
    );

    const ok = check(response, {
        'HTTP status is correct': (r) => r.status === expectedStatus,
    });

    errors.add(!ok);

    return ok ? response : null;
}

    export default function () {
        const plan = {
            title: `Sharding Load Test ${__VU}-${__ITER}`,
            description: 'CRUD load testing',
            budget: 500,
            currency: 'USD',
        };

        const created = request(
            'POST', '/api/travel-plans', plan, 'write', 201
        );

        if (!created) return;

        const data = created.json();
        const id = data.id;

        const validCreate = check(data, {
            'new plan has UUID': (p) => !!p.id,
            'new plan version is 0': (p) => p.version === 0,
        });

        if (!validCreate) {
            errors.add(true);
            request('DELETE', `/api/travel-plans/${id}`, null, 'write', 204);
            return;
        }

        sleep(1);

        const read = request(
            'GET', `/api/travel-plans/${id}`, null, 'read', 200
        );

        if (!read) {
            request('DELETE', `/api/travel-plans/${id}`, null, 'write', 204);
            return;
        }

        sleep(1);

        const updated = request(
            'PUT',
            `/api/travel-plans/${id}`,
            {title: 'Updated Sharding Load Test', version: data.version},
            'write',
            200
        );

        if (updated) {
            const updatedData = updated.json();

            const validUpdate = check(updatedData, {
                'version incremented': (p) => p.version === data.version + 1,
            });

            if (!validUpdate) errors.add(true);
        }

        sleep(0.5);

        const deleted = request(
            'DELETE', `/api/travel-plans/${id}`, null, 'write', 204
        );

        if (deleted) {
            request(
                'GET', `/api/travel-plans/${id}`, null, 'read', 404
            );
        }

        sleep(1);
    }