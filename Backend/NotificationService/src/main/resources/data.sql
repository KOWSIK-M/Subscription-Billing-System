-- Seed email templates for the Notification Service
-- Place this in notification-service/src/main/resources/data.sql

-- Password Reset OTP Email (used for all password reset flows and initial request)
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'PASSWORD_RESET_OTP',
    'Your Password Reset Code',
    'Hi {{firstName}},

We received a request to reset your password for your account ({{username}}).

Your one-time password (OTP) is: {{otp}}

This code will expire in {{expiryMinutes}} minutes.

Do not share this code with anyone. If you did not request this, please ignore this email.

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Password Reset Success (sent after password is successfully reset)
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'PASSWORD_RESET_SUCCESS',
    'Your Password Has Been Successfully Reset',
    'Hi {{firstName}},

Your password for account ({{username}}) has been successfully reset.

If you did not make this change or did not request a password reset, please contact our support team immediately.

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Welcome Email (sent after registration)
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'WELCOME',
    'Welcome to Subscription Billing System!',
    'Hi {{firstName}},

Welcome to the Subscription Billing System! Your account ({{username}}) has been created successfully.

You can now browse our plans and subscribe to the one that fits your needs.

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Invoice Created
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'INVOICE_CREATED',
    'New Invoice — {{invoiceNumber}}',
    'Hi {{firstName}},

A new invoice has been generated for your subscription.

Invoice Number: {{invoiceNumber}}
Amount: {{currency}} {{amount}}
Due Date: {{dueDate}}

Please ensure payment is completed before the due date.

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Payment Success
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'PAYMENT_SUCCESS',
    'Payment Received — {{invoiceNumber}}',
    'Hi {{firstName}},

We have received your payment for invoice {{invoiceNumber}}.

Amount Paid: {{currency}} {{amount}}

Thank you for your continued subscription!

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Payment Failed
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'PAYMENT_FAILED',
    'Payment Failed — Action Required',
    'Hi {{firstName}},

We were unable to process your payment for invoice {{invoiceNumber}}.

Amount: {{currency}} {{amount}}

Please update your payment method or try again.

If you need assistance, contact our support team.

Thanks,
Subscription Billing System Team',
    NOW()
);

-- Subscription Cancelled
INSERT IGNORE INTO templates (name, subject, body, created_at)
VALUES (
    'SUBSCRIPTION_CANCELLED',
    'Your Subscription Has Been Cancelled',
    'Hi {{firstName}},

Your subscription ({{planName}}) has been cancelled as requested.

If this was a mistake, you can resubscribe anytime from your dashboard.

We hope to see you back soon!

Thanks,
Subscription Billing System Team',
    NOW()
);