CREATE TABLE public.travel_plans (
                                     id uuid NOT NULL,
                                     budget numeric(10,2),
                                     currency varchar(3),
                                     description varchar(255),
                                     end_date date,
                                     is_public boolean,
                                     start_date date,
                                     title varchar(200) NOT NULL,
                                     version integer,
                                     CONSTRAINT travel_plans_pkey PRIMARY KEY (id),
                                     CONSTRAINT travel_plans_version_check CHECK (version >= 0)
);

CREATE TABLE public.locations (
                                  id uuid NOT NULL,
                                  address varchar(255),
                                  arrival_date timestamp(6) with time zone,
                                  budget numeric(38,2),
                                  departure_date timestamp(6) with time zone,
                                  latitude numeric(38,2),
                                  longitude numeric(38,2),
                                  name varchar(200) NOT NULL,
                                  notes varchar(255),
                                  version bigint,
                                  visit_order integer,
                                  travel_plan_id uuid NOT NULL,

                                  CONSTRAINT locations_pkey PRIMARY KEY (id),

                                  CONSTRAINT fk_locations_travel_plan
                                      FOREIGN KEY (travel_plan_id)
                                          REFERENCES public.travel_plans(id),

                                  CONSTRAINT uq_locations_plan_visit_order
                                      UNIQUE (travel_plan_id, visit_order)
);

CREATE INDEX idx_locations_travel_plan_id
    ON public.locations(travel_plan_id);