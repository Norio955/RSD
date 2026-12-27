-- migrate Location attributes to JSONB

ALTER TABLE public.locations
    ADD COLUMN IF NOT EXISTS details jsonb;

-- Migrate existing relational values to JSONB
UPDATE public.locations
SET details = jsonb_strip_nulls(
        jsonb_build_object(
                'address', address,
                'coordinates', jsonb_build_object(
                        'latitude', latitude,
                        'longitude', longitude
                               ),
                'budget', budget,
                'notes', notes
        )
              )
WHERE details IS NULL;

-- Default for new locations
ALTER TABLE public.locations
    ALTER COLUMN details SET DEFAULT '{}'::jsonb;

-- JSONB must contain an object
ALTER TABLE public.locations
    ADD CONSTRAINT locations_details_object_check
        CHECK (jsonb_typeof(details) = 'object');

-- Index for JSONB containment searches
CREATE INDEX IF NOT EXISTS idx_locations_details_gin
    ON public.locations USING gin (details);