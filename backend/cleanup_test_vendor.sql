-- Delete test vendor and user
DELETE FROM vendors WHERE contact_email = 'zaelyn.izael@forliion.com';
DELETE FROM users WHERE email = 'zaelyn.izael@forliion.com';
DELETE FROM pending_vendor_registrations WHERE email = 'zaelyn.izael@forliion.com';
