
CREATE EXTENSION IF NOT EXISTS citext;
DROP VIEW  IF EXISTS v_vehicle_detail    CASCADE;
DROP TABLE IF EXISTS police_report       CASCADE;
DROP TABLE IF EXISTS service_record      CASCADE;
DROP TABLE IF EXISTS vehicle             CASCADE;
DROP TABLE IF EXISTS customer            CASCADE;
DROP TABLE IF EXISTS officer             CASCADE;

-- Customer (vehicle owner)
CREATE TABLE customer (
    customer_id  SERIAL       PRIMARY KEY,
    name         VARCHAR(100) NOT NULL,
    address      TEXT,
    phone        VARCHAR(30),
    email        CITEXT       UNIQUE
);

-- Officer (police officer)
CREATE TABLE officer (
    officer_id   SERIAL      PRIMARY KEY,
    name         VARCHAR(100) NOT NULL,
    phone        VARCHAR(30),
    email        CITEXT,
    badge_number VARCHAR(20)  NOT NULL UNIQUE,
    precinct     VARCHAR(100)
);

-- Vehicle
CREATE TABLE vehicle (
    vehicle_id          SERIAL       PRIMARY KEY,
    registration_number VARCHAR(20)  NOT NULL UNIQUE,
    make                VARCHAR(60)  NOT NULL,
    model               VARCHAR(60)  NOT NULL,
    year                SMALLINT     NOT NULL CHECK (year BETWEEN 1900 AND 2100),
    owner_id            INT          REFERENCES customer(customer_id) ON DELETE SET NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'Active'
                            CHECK (status IN ('Active','Stolen','Expired','Impounded'))
);

-- Service Record (Workshop module)
CREATE TABLE service_record (
    service_id   SERIAL       PRIMARY KEY,
    vehicle_id   INT          NOT NULL REFERENCES vehicle(vehicle_id) ON DELETE CASCADE,
    service_date DATE         NOT NULL DEFAULT CURRENT_DATE,
    service_type VARCHAR(100) NOT NULL,
    description  TEXT,
    cost         NUMERIC(10,2) NOT NULL DEFAULT 0
);

-- Police Report (Police module)
CREATE TABLE police_report (
    report_id    SERIAL      PRIMARY KEY,
    vehicle_id   INT         NOT NULL REFERENCES vehicle(vehicle_id) ON DELETE CASCADE,
    report_date  DATE        NOT NULL DEFAULT CURRENT_DATE,
    report_type  VARCHAR(50) NOT NULL
                     CHECK (report_type IN ('Theft','Accident','Violation','Inspection','Other')),
    description  TEXT,
    officer_name VARCHAR(100) NOT NULL,
    status       VARCHAR(20) NOT NULL DEFAULT 'Open'
                     CHECK (status IN ('Open','Closed','Pending'))
);


CREATE INDEX idx_vehicle_registration ON vehicle(registration_number);
CREATE INDEX idx_vehicle_owner        ON vehicle(owner_id);
CREATE INDEX idx_service_vehicle      ON service_record(vehicle_id);
CREATE INDEX idx_report_vehicle       ON police_report(vehicle_id);


CREATE VIEW v_vehicle_detail AS
SELECT
    v.vehicle_id,
    v.registration_number,
    v.make,
    v.model,
    v.year,
    v.status,
    v.owner_id,
    COALESCE(c.name, 'Unknown') AS owner_name,
    c.phone                     AS owner_phone,
    c.email                     AS owner_email
FROM vehicle v
LEFT JOIN customer c ON v.owner_id = c.customer_id;


CREATE OR REPLACE PROCEDURE sp_insert_vehicle(
    p_registration VARCHAR,
    p_make         VARCHAR,
    p_model        VARCHAR,
    p_year         INT,
    p_owner_id     INT,
    p_status       VARCHAR
)
LANGUAGE plpgsql AS $$
BEGIN
    -- Validate year range
    IF p_year < 1900 OR p_year > 2100 THEN
        RAISE EXCEPTION 'Invalid vehicle year: %', p_year;
    END IF;

    -- Insert (duplicate registration raises unique violation automatically)
    INSERT INTO vehicle(registration_number, make, model, year, owner_id, status)
    VALUES (p_registration, p_make, p_model, p_year, p_owner_id, p_status);
END;
$$;


CREATE OR REPLACE PROCEDURE sp_flag_stolen(
    p_registration VARCHAR,
    p_officer_name VARCHAR,
    p_description  TEXT
)
LANGUAGE plpgsql AS $$
DECLARE
    v_id INT;
BEGIN
    SELECT vehicle_id INTO v_id
    FROM vehicle
    WHERE registration_number = p_registration;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Vehicle % not found', p_registration;
    END IF;

    UPDATE vehicle SET status = 'Stolen' WHERE vehicle_id = v_id;

    INSERT INTO police_report(vehicle_id, report_date, report_type, description, officer_name, status)
    VALUES (v_id, CURRENT_DATE, 'Theft', p_description, p_officer_name, 'Open');
END;
$$;


INSERT INTO customer(name, address, phone, email) VALUES
    ('Thabo Nkosi',     '123 Kingsway, Maseru',        '22201234', 'thabo@example.com'),
    ('Mpho Lesotho',    '45 Main Road, Leribe',         '22205678', 'mpho@example.com'),
    ('Lerato Molefe',   '78 Pioneer Rd, Mafeteng',      '22209012', 'lerato@example.com'),
    ('Tšepang Mokoena', '12 Ha Abia, Maseru',           '22203456', 'tsepang@example.com'),
    ('Palesa Dlamini',  '34 Moshoeshoe Rd, Maseru',     '22207890', 'palesa@example.com'),
    ('Rethabile Sithole','56 Lerotholi Ave, Maseru',    '22201111', 'rethabile@example.com'),
    ('Neo Molapo',      '89 Lancer Rd, Maseru',         '22202222', 'neo@example.com'),
    ('Sello Tau',       '22 Tšosane Rd, Leribe',        '22203333', 'sello@example.com');

INSERT INTO officer(name, phone, email, badge_number, precinct) VALUES
    ('Insp. Mohlomi',  '22200001', 'mohlomi@police.ls', 'BADGE-001', 'Central'),
    ('Sgt. Lefoka',    '22200002', 'lefoka@police.ls',  'BADGE-002', 'Northern'),
    ('Cpl. Rammusi',   '22200003', 'rammusi@police.ls', 'BADGE-003', 'Southern');

INSERT INTO vehicle(registration_number, make, model, year, owner_id, status) VALUES
    ('ABC-001', 'Toyota',   'Corolla',  2020, 1, 'Active'),
    ('LES-202', 'Ford',     'Ranger',   2019, 2, 'Active'),
    ('MSU-303', 'Hyundai',  'Tucson',   2022, 3, 'Active'),
    ('STO-404', 'Nissan',   'NP200',    2018, 4, 'Expired'),
    ('JHB-505', 'VW',       'Polo',     2021, 5, 'Active'),
    ('DUR-606', 'BMW',      '318i',     2023, 6, 'Active'),
    ('CPT-707', 'Mercedes', 'C200',     2017, 7, 'Stolen'),
    ('PTA-808', 'Kia',      'Sportage', 2022, 8, 'Active');

INSERT INTO service_record(vehicle_id, service_date, service_type, description, cost) VALUES
    (1, '2024-03-12', 'Oil Change',       'Full synthetic 5W-30 oil',         450.00),
    (2, '2024-04-05', 'Brake Inspection', 'Rear brake pads replaced',        1200.00),
    (3, '2024-04-18', 'Tyre Rotation',    'All 4 tyres rotated and balanced',  250.00),
    (1, '2024-05-01', 'Air Filter',       'Engine air filter replaced',        180.00),
    (5, '2024-05-10', 'Transmission',     'Fluid flush and filter change',     900.00),
    (6, '2024-06-02', 'Battery',          '12V AGM battery replaced',          650.00);

INSERT INTO police_report(vehicle_id, report_date, report_type, description, officer_name, status) VALUES
    (7, '2024-03-25', 'Theft',    'Vehicle stolen from parking lot — Lesotho Sun', 'Insp. Mohlomi', 'Open'),
    (4, '2024-02-14', 'Accident', 'Minor rear-end collision on Kingsway',          'Sgt. Lefoka',   'Closed'),
    (5, '2024-04-10', 'Violation','Speeding — 80 km/h in 60 zone, fine M200',      'Cpl. Rammusi',  'Closed');
