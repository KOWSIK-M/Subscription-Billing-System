
INSERT INTO plan ( name, price, billing_cycle, category, tier, active)
VALUES ('Monthly Lite Plan for Home', 99.0, 'MONTHLY', 'HOME', 'LITE', true);

INSERT INTO plan ( name, price, billing_cycle, category, tier, active)
VALUES ('Yearly Medium Plan for Home', 999.0, 'YEARLY', 'HOME', 'MEDIUM', true);

INSERT INTO plan ( name, price, billing_cycle, category, tier, active)
VALUES ('Monthly Medium Plan for Office', 399.0, 'MONTHLY', 'OFFICE', 'MEDIUM', true);

INSERT INTO plan (name, price, billing_cycle, category, tier, active)
VALUES ('Yearly Heavy Plan for Office', 1599.0, 'YEARLY', 'OFFICE', 'HEAVY', true);


INSERT INTO subscription ( user_id, plan_id, status, start_date, next_billing_date)
VALUES (101, 1, 'ACTIVE', '2026-04-04', '2026-05-04');

INSERT INTO subscription ( user_id, plan_id, status, start_date, next_billing_date)
VALUES (102, 2, 'ACTIVE', '2026-04-08', '2027-04-08');
