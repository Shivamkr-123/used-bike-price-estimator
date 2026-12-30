-- Add India launch year to prevent impossible pre-launch registration years.
-- Existing V1 and V2 migrations remain untouched.

ALTER TABLE bike_variants
    ADD COLUMN launch_year INTEGER NOT NULL DEFAULT 1990;

UPDATE bike_variants SET launch_year = 2004 WHERE brand = 'Hero'          AND model = 'Splendor Plus'  AND variant = 'Self Alloy i3S';
UPDATE bike_variants SET launch_year = 2009 WHERE brand = 'Hero'          AND model = 'HF Deluxe'      AND variant = 'Self Start Alloy';
UPDATE bike_variants SET launch_year = 2005 WHERE brand = 'Hero'          AND model = 'Glamour'        AND variant = 'Xtec Drum';
UPDATE bike_variants SET launch_year = 2006 WHERE brand = 'Honda'         AND model = 'Shine'          AND variant = '125 Disc';
UPDATE bike_variants SET launch_year = 2019 WHERE brand = 'Honda'         AND model = 'SP 125'         AND variant = 'Disc';
UPDATE bike_variants SET launch_year = 2004 WHERE brand = 'Honda'         AND model = 'Unicorn'        AND variant = 'Standard';
UPDATE bike_variants SET launch_year = 2020 WHERE brand = 'Honda'         AND model = 'CB350'          AND variant = 'DLX Pro';
UPDATE bike_variants SET launch_year = 2009 WHERE brand = 'Royal Enfield' AND model = 'Classic 350'    AND variant = 'Halcyon Single ABS';
UPDATE bike_variants SET launch_year = 1990 WHERE brand = 'Royal Enfield' AND model = 'Bullet 350'     AND variant = 'Standard Military';
UPDATE bike_variants SET launch_year = 2022 WHERE brand = 'Royal Enfield' AND model = 'Hunter 350'     AND variant = 'Dapper';
UPDATE bike_variants SET launch_year = 2020 WHERE brand = 'Royal Enfield' AND model = 'Meteor 350'     AND variant = 'Fireball';
UPDATE bike_variants SET launch_year = 2001 WHERE brand = 'Bajaj'         AND model = 'Pulsar 150'     AND variant = 'Single Disc';
UPDATE bike_variants SET launch_year = 2012 WHERE brand = 'Bajaj'         AND model = 'Pulsar NS200'   AND variant = 'Dual Channel ABS';
UPDATE bike_variants SET launch_year = 2018 WHERE brand = 'Bajaj'         AND model = 'Platina 110'    AND variant = 'ABS';
UPDATE bike_variants SET launch_year = 2018 WHERE brand = 'TVS'           AND model = 'Apache RTR 160' AND variant = '4V Dual Disc';
UPDATE bike_variants SET launch_year = 2021 WHERE brand = 'TVS'           AND model = 'Raider 125'     AND variant = 'Split Seat';
UPDATE bike_variants SET launch_year = 2023 WHERE brand = 'Yamaha'        AND model = 'FZ-S FI V4'     AND variant = 'Deluxe';
UPDATE bike_variants SET launch_year = 2022 WHERE brand = 'Yamaha'        AND model = 'MT-15 V2'       AND variant = 'Standard';
UPDATE bike_variants SET launch_year = 2021 WHERE brand = 'Yamaha'        AND model = 'R15 V4'         AND variant = 'Racing Blue';
UPDATE bike_variants SET launch_year = 2012 WHERE brand = 'KTM'           AND model = 'Duke 200'       AND variant = 'Standard';
UPDATE bike_variants SET launch_year = 2014 WHERE brand = 'KTM'           AND model = 'RC 200'         AND variant = 'GP Edition';
UPDATE bike_variants SET launch_year = 2015 WHERE brand = 'Suzuki'        AND model = 'Gixxer SF'      AND variant = 'Standard';

ALTER TABLE bike_variants
    ALTER COLUMN launch_year DROP DEFAULT;

ALTER TABLE bike_variants
    ADD CONSTRAINT chk_bike_variant_launch_year CHECK (launch_year >= 1990);
