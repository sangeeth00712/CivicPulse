-- ============================================================================
-- CivicPulse V2 Reference Seed Data
-- Non-sensitive operational defaults (departments, categories, areas, sources)
-- ============================================================================

INSERT INTO departments (code, name, description) VALUES
('ROADS_ENG', 'Roads and Engineering', 'Road surface repair, potholes, and carriageway maintenance'),
('ELECTRICAL', 'Electrical', 'Public street lighting, poles, and electrical fixtures'),
('TRAFFIC_MGMT', 'Traffic Management', 'Traffic signals, intersections, and road signage'),
('DRAINAGE', 'Drainage', 'Stormwater drains, culverts, and blockage clearance'),
('SANITATION', 'Sanitation', 'Solid waste clearance and public cleanliness'),
('WATER_SUPPLY', 'Water Supply', 'Municipal water pipelines, valves, and leakage repair'),
('PUBLIC_WORKS', 'Public Works', 'Footpaths, civic structures, and public property maintenance');

INSERT INTO categories (code, name, description, default_department_id) VALUES
('POTHOLE', 'Pothole', 'Road surface cavities and pavement depressions', (SELECT id FROM departments WHERE code = 'ROADS_ENG')),
('ROAD_DAMAGE', 'Damaged Road', 'Cracked asphalt, road subsidence, or damaged carriageway', (SELECT id FROM departments WHERE code = 'ROADS_ENG')),
('STREETLIGHT', 'Nonfunctional Streetlight', 'Outage, flickering, or damaged street lamp post', (SELECT id FROM departments WHERE code = 'ELECTRICAL')),
('TRAFFIC_SIGNAL', 'Traffic Signal Failure', 'Malfunctioning or unpowered intersection traffic lights', (SELECT id FROM departments WHERE code = 'TRAFFIC_MGMT')),
('DRAINAGE', 'Drainage Blockage', 'Blocked stormwater drain, overflowing manhole, or waterlogging', (SELECT id FROM departments WHERE code = 'DRAINAGE')),
('GARBAGE', 'Garbage Accumulation', 'Uncollected waste pile or overflowing public bin', (SELECT id FROM departments WHERE code = 'SANITATION')),
('WATER_LEAKAGE', 'Water Leakage', 'Burst or leaking municipal water supply pipe', (SELECT id FROM departments WHERE code = 'WATER_SUPPLY')),
('PUBLIC_PROPERTY', 'Damaged Public Property', 'Damaged municipal railings, benches, or civic assets', (SELECT id FROM departments WHERE code = 'PUBLIC_WORKS')),
('FOOTPATH_DAMAGE', 'Broken Footpath', 'Broken pedestrian pavement slabs or unsafe sidewalk', (SELECT id FROM departments WHERE code = 'PUBLIC_WORKS'));

INSERT INTO areas (name, city, center_lat, center_lng) VALUES
('Hanamkonda', 'Warangal', 18.0072000, 79.5584000),
('Kazipet', 'Warangal', 17.9756000, 79.5063000),
('Warangal', 'Warangal', 17.9689000, 79.5941000),
('Subedari', 'Warangal', 18.0005000, 79.5469000),
('Naim Nagar', 'Warangal', 18.0138000, 79.5512000);

INSERT INTO data_sources (code, name, source_type, description, is_synthetic) VALUES
('CITIZEN_PORTAL', 'Direct Citizen Report', 'CITIZEN', 'Complaints submitted directly by registered citizens', FALSE),
('FIELD_SURVEY', 'Field Survey Observation', 'FIELD_SURVEY', 'Structured observations recorded during field inspections', FALSE),
('MUNICIPAL_CSV', 'Authorized Municipal CSV', 'MUNICIPAL_RECORD', 'Authorized municipal maintenance records imported via CSV', FALSE),
('PUBLIC_DATASET', 'Public Infrastructure Dataset', 'PUBLIC_DATASET', 'Open civic dataset records imported with attribution', FALSE),
('SYNTHETIC_DEMO', 'Synthetic Demonstration Dataset', 'SYNTHETIC', 'Labelled synthetic test incidents excluded from real-data analytics by default', TRUE);

INSERT INTO tracking_sequences (seq_year, next_val) VALUES (2026, 1);

INSERT INTO priority_config (
    severity_weight,
    urgency_weight,
    impact_weight,
    critical_sla_hours,
    high_sla_hours,
    medium_sla_hours,
    low_sla_hours,
    duplicate_radius_meters,
    similarity_threshold,
    test_mode_short_sla
) VALUES (
    0.50, 0.30, 0.20, 6, 24, 48, 72, 50, 75.00, FALSE
);
