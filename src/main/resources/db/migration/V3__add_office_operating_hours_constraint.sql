ALTER TABLE office_operating_hours
    ADD CONSTRAINT uk_office_operating_hours_office_day
        UNIQUE (office_id, day_of_week);
