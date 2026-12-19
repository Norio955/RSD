# Test 1: Create travel plan in the correct shard
POST {{host}}/api/travel-plans
Content-Type: application/json
{
  "title": "Sharding CRUD Test",
  "description": "Testing CRUD with 16 PostgreSQL shards",
  "start_date": "2026-12-20",
  "end_date": "2026-12-25",
  "budget": 2500.00,
  "currency": "EUR",
  "is_public": true
}

HTTP 201
[Captures]
plan_id: jsonpath "$.id"
plan_version: jsonpath "$.version"

[Asserts]
jsonpath "$.title" == "Sharding CRUD Test"
jsonpath "$.description" == "Testing CRUD with 16 PostgreSQL shards"
jsonpath "$.budget" == 2500.00
jsonpath "$.currency" == "EUR"
jsonpath "$.is_public" == true
jsonpath "$.version" == 0
jsonpath "$.id" matches "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$"

# Test 2: Read travel plan by UUID
GET {{host}}/api/travel-plans/{{plan_id}}

HTTP 200
[Asserts]
jsonpath "$.id" == "{{plan_id}}"
jsonpath "$.title" == "Sharding CRUD Test"
jsonpath "$.version" == 0
jsonpath "$.locations" exists

# Test 3: Update travel plan
PUT {{host}}/api/travel-plans/{{plan_id}}
Content-Type: application/json
{
  "title": "Sharding CRUD Test Updated",
  "description": "Updated through shard routing",
  "budget": 2800.00,
  "version": {{plan_version}}
}

HTTP 200
[Captures]
updated_version: jsonpath "$.version"

[Asserts]
jsonpath "$.id" == "{{plan_id}}"
jsonpath "$.title" == "Sharding CRUD Test Updated"
jsonpath "$.description" == "Updated through shard routing"
jsonpath "$.budget" == 2800.00
jsonpath "$.version" == 1

# Test 4: Reject outdated version
PUT {{host}}/api/travel-plans/{{plan_id}}
Content-Type: application/json
{
  "title": "Should Fail Update",
  "version": {{plan_version}}
}

HTTP 409
[Asserts]
jsonpath "$.error" contains "Conflict"

# Test 5: Confirm data was not overwritten
GET {{host}}/api/travel-plans/{{plan_id}}

HTTP 200
[Asserts]
jsonpath "$.title" == "Sharding CRUD Test Updated"
jsonpath "$.version" == 1

# Test 6: Delete travel plan
DELETE {{host}}/api/travel-plans/{{plan_id}}

HTTP 204

# Test 7: Verify deletion
GET {{host}}/api/travel-plans/{{plan_id}}

HTTP 404
[Asserts]
jsonpath "$.error" contains "not found"