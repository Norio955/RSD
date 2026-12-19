# Setup: Create travel plan for sharded location tests
POST {{host}}/api/travel-plans
Content-Type: application/json
{
  "title": "Sharded Location Test Plan",
  "description": "Testing location management across shards"
}

HTTP 201
[Captures]
location_plan_id: jsonpath "$.id"

[Asserts]
jsonpath "$.version" == 0

# Test 1: Add first location
POST {{host}}/api/travel-plans/{{location_plan_id}}/locations
Content-Type: application/json
{
  "name": "Eiffel Tower",
  "address": "Champ de Mars, Paris",
  "latitude": 48.8584,
  "longitude": 2.2945,
  "budget": 25.00
}

HTTP 201
[Captures]
location1_id: jsonpath "$.id"
location1_version: jsonpath "$.version"

[Asserts]
jsonpath "$.name" == "Eiffel Tower"
jsonpath "$.visit_order" == 1
jsonpath "$.version" == 0
jsonpath "$.travel_plan_id" == "{{location_plan_id}}"

# Test 2: Add second location
POST {{host}}/api/travel-plans/{{location_plan_id}}/locations
Content-Type: application/json
{
  "name": "Louvre Museum",
  "budget": 15.00
}

HTTP 201
[Captures]
location2_id: jsonpath "$.id"

[Asserts]
jsonpath "$.visit_order" == 2
jsonpath "$.travel_plan_id" == "{{location_plan_id}}"

# Test 3: Add third location
POST {{host}}/api/travel-plans/{{location_plan_id}}/locations
Content-Type: application/json
{
  "name": "Arc de Triomphe",
  "budget": 12.00
}

HTTP 201
[Captures]
location3_id: jsonpath "$.id"

[Asserts]
jsonpath "$.visit_order" == 3

# Test 4: Read parent plan with locations
GET {{host}}/api/travel-plans/{{location_plan_id}}

HTTP 200
[Asserts]
jsonpath "$.locations" count == 3

# Test 5: Update location through parent shard
PUT {{host}}/api/travel-plans/{{location_plan_id}}/locations/{{location1_id}}
Content-Type: application/json
{
  "name": "Eiffel Tower Night Visit",
  "budget": 30.00,
  "notes": "Updated through shard routing",
  "version": {{location1_version}}
}

HTTP 200
[Captures]
updated_location_version: jsonpath "$.version"

[Asserts]
jsonpath "$.name" == "Eiffel Tower Night Visit"
jsonpath "$.budget" == 30.00
jsonpath "$.version" == 1
jsonpath "$.travel_plan_id" == "{{location_plan_id}}"

# Test 6: Reject outdated location update
PUT {{host}}/api/travel-plans/{{location_plan_id}}/locations/{{location1_id}}
Content-Type: application/json
{
  "name": "Outdated Location Update",
  "version": {{location1_version}}
}

HTTP 409
[Asserts]
jsonpath "$.error" contains "Conflict"

# Test 7: Delete second location
DELETE {{host}}/api/travel-plans/{{location_plan_id}}/locations/{{location2_id}}

HTTP 204

# Test 8: Verify deleted location cannot be deleted again
DELETE {{host}}/api/travel-plans/{{location_plan_id}}/locations/{{location2_id}}

HTTP 404

# Test 9: Verify remaining locations
GET {{host}}/api/travel-plans/{{location_plan_id}}

HTTP 200
[Asserts]
jsonpath "$.locations" count == 2

# Cleanup: Delete parent plan
DELETE {{host}}/api/travel-plans/{{location_plan_id}}

HTTP 204

# Verify cleanup
GET {{host}}/api/travel-plans/{{location_plan_id}}

HTTP 404