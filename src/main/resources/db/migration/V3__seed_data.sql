-- Seed reference tariffs (admin user seeded via DataSeeder component)

INSERT INTO tariffs (id, name, meter_type, tariff_type, unit_price, fixed_charge, vat_percentage, late_penalty_percentage, effective_from, is_active, version)
VALUES
    (uuid_generate_v4(), 'Water Flat Rate 2024', 'WATER', 'FLAT', 350.00, 2000.00, 18.00, 5.00, '2024-01-01', TRUE, 1),
    (uuid_generate_v4(), 'Electricity Flat Rate 2024', 'ELECTRICITY', 'FLAT', 120.00, 1500.00, 18.00, 5.00, '2024-01-01', TRUE, 1);
