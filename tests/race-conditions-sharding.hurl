# Setup: Create travel plan
POST {{host}}/api/travel-plans
Content-Type: application/json
{
  "title": "Sharding Race Condition Test",
  "description": "Optimistic locking and location ordering",
  "budget": 1000.00
}

HTTP 201
[Captures]
race_plan_id: jsonpath "$.id"
initial_version: jsonpath "$.version"

[Asserts]
jsonpath "$.version" == 0

# Test 1: First update succeeds
PUT {{host}}/api/travel-plans/{{race_plan_id}}
Content-Type: application/json
{
  "title": "First Update",
  "budget": 1100.00,
  "version": {{initial_version}}
}

HTTP 200
[Asserts]
jsonpath "$.version" == 1
jsonpath "$.title" == "First Update"

# Test 2: Outdated update is rejected
PUT {{host}}/api/travel-plans/{{race_plan_id}}
Content-Type: application/json
{
  "title": "Second Update Should Fail",
  "budget": 1200.00,
  "version": {{initial_version}}
}

HTTP 409
[Asserts]
jsonpath "$.error" contains "Conflict"

# Test 3: Original update remains intact
GET {{host}}/api/travel-plans/{{race_plan_id}}

HTTP 200
[Asserts]
jsonpath "$.title" == "First Update"
jsonpath "$.budget" == 1100.00
jsonpath "$.version" == 1

# Test 4: Add location A
POST {{host}}/api/travel-plans/{{race_plan_id}}/locations
Content-Type: application/json
{
  "name": "Location A",
  "budget": 100.00
}

HTTP 201
[Asserts]
jsonpath "$.visit_order" == 1

# Test 5: Add location B
POST {{host}}/api/travel-plans/{{race_plan_id}}/locations
Content-Type: application/json
{
  "name": "Location B",
  "budget": 150.00
}

HTTP 201
[Asserts]
jsonpath "$.visit_order" == 2

# Test 6: Add location C
POST {{host}}/api/travel-plans/{{race_plan_id}}/locations
Content-Type: application/json
{
  "name": "Location C",
  "budget": 200.00
}

HTTP 201
[Asserts]
jsonpath "$.visit_order" == 3

# Test 7: Verify locations
GET {{host}}/api/travel-plans/{{race_plan_id}}

HTTP 200
[Asserts]
jsonpath "$.locations" count == 3

# Test 8: Cascade delete parent
DELETE {{host}}/api/travel-plans/{{race_plan_id}}

HTTP 204

# Test 9: Parent no longer exists
GET {{host}}/api/travel-plans/{{race_plan_id}}

HTTP 404