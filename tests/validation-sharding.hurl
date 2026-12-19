# TravelPlan validation - sharding

# 1. Missing title
POST {{host}}/api/travel-plans
Content-Type: application/json
{
  "description": "Missing title"
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 2. Blank title
POST {{host}}/api/travel-plans
Content-Type: application/json
{
  "title": " "
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 3. Negative budget
POST {{host}}/api/travel-plans
Content-Type: application/json
{
  "title": "Invalid Budget",
  "budget": -500
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 4. Invalid currency
POST {{host}}/api/travel-plans
Content-Type: application/json
{
  "title": "Invalid Currency",
  "currency": "EURO"
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 5. Invalid date range
POST {{host}}/api/travel-plans
Content-Type: application/json
{
  "title": "Invalid Dates",
  "start_date": "2026-12-25",
  "end_date": "2026-12-20"
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 6. Valid plan
POST {{host}}/api/travel-plans
Content-Type: application/json
{
  "title": "Sharding Validation Test",
  "budget": 500.00,
  "currency": "USD"
}
HTTP 201
[Captures]
plan_id: jsonpath "$.id"
plan_version: jsonpath "$.version"
[Asserts]
jsonpath "$.version" == 0

# 7. PUT without version
PUT {{host}}/api/travel-plans/{{plan_id}}
Content-Type: application/json
{
  "title": "Missing Version"
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 8. PUT with negative version
PUT {{host}}/api/travel-plans/{{plan_id}}
Content-Type: application/json
{
  "title": "Negative Version",
  "version": -1
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 9. Invalid location name
POST {{host}}/api/travel-plans/{{plan_id}}/locations
Content-Type: application/json
{
  "name": "",
  "budget": 100
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 10. Invalid latitude
POST {{host}}/api/travel-plans/{{plan_id}}/locations
Content-Type: application/json
{
  "name": "Invalid Latitude",
  "latitude": 91.0
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 11. Invalid longitude
POST {{host}}/api/travel-plans/{{plan_id}}/locations
Content-Type: application/json
{
  "name": "Invalid Longitude",
  "longitude": 181.0
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 12. Invalid location time range
POST {{host}}/api/travel-plans/{{plan_id}}/locations
Content-Type: application/json
{
  "name": "Invalid Time Range",
  "arrival_date": "2026-12-22T15:00:00Z",
  "departure_date": "2026-12-22T09:00:00Z"
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 13. Valid location
POST {{host}}/api/travel-plans/{{plan_id}}/locations
Content-Type: application/json
{
  "name": "Valid Location",
  "budget": 150.00
}
HTTP 201
[Captures]
location_id: jsonpath "$.id"
location_version: jsonpath "$.version"
[Asserts]
jsonpath "$.visit_order" == 1

# 14. Invalid location update
PUT {{host}}/api/travel-plans/{{plan_id}}/locations/{{location_id}}
Content-Type: application/json
{
  "name": "Invalid Update",
  "latitude": -91.0,
  "version": {{location_version}}
}
HTTP 400
[Asserts]
jsonpath "$.error" exists

# 15. Nonexistent location
PUT {{host}}/api/travel-plans/{{plan_id}}/locations/00000000-0000-0000-0000-000000000000
Content-Type: application/json
{
  "name": "Ghost Location",
  "version": 0
}
HTTP 404
[Asserts]
jsonpath "$.error" exists

# 16. Nonexistent plan
POST {{host}}/api/travel-plans/00000000-0000-0000-0000-000000000000/locations
Content-Type: application/json
{
  "name": "Orphan Location"
}
HTTP 404
[Asserts]
jsonpath "$.error" exists

# 17. Cleanup
DELETE {{host}}/api/travel-plans/{{plan_id}}
HTTP 204

# 18. Verify cleanup
GET {{host}}/api/travel-plans/{{plan_id}}
HTTP 404