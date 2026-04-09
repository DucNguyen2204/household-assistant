-- System categories: user_id IS NULL means available to all users
INSERT INTO categories (id, user_id, name, type, color, icon, is_system) VALUES
-- Income categories
(gen_random_uuid(), NULL, 'Salary',        'INCOME', '#22c55e', 'briefcase',    TRUE),
(gen_random_uuid(), NULL, 'Freelance',     'INCOME', '#16a34a', 'laptop',       TRUE),
(gen_random_uuid(), NULL, 'Investment',    'INCOME', '#15803d', 'trending-up',  TRUE),
(gen_random_uuid(), NULL, 'Gift',          'INCOME', '#86efac', 'gift',         TRUE),
(gen_random_uuid(), NULL, 'Other Income',  'INCOME', '#bbf7d0', 'plus-circle',  TRUE),
-- Expense categories
(gen_random_uuid(), NULL, 'Food & Dining', 'EXPENSE', '#ef4444', 'utensils',      TRUE),
(gen_random_uuid(), NULL, 'Transport',     'EXPENSE', '#f97316', 'car',           TRUE),
(gen_random_uuid(), NULL, 'Housing',       'EXPENSE', '#eab308', 'home',          TRUE),
(gen_random_uuid(), NULL, 'Utilities',     'EXPENSE', '#84cc16', 'zap',           TRUE),
(gen_random_uuid(), NULL, 'Healthcare',    'EXPENSE', '#06b6d4', 'heart',         TRUE),
(gen_random_uuid(), NULL, 'Shopping',      'EXPENSE', '#8b5cf6', 'shopping-bag',  TRUE),
(gen_random_uuid(), NULL, 'Entertainment', 'EXPENSE', '#ec4899', 'film',          TRUE),
(gen_random_uuid(), NULL, 'Education',     'EXPENSE', '#6366f1', 'book',          TRUE),
(gen_random_uuid(), NULL, 'Subscriptions', 'EXPENSE', '#14b8a6', 'repeat',        TRUE),
(gen_random_uuid(), NULL, 'Personal Care', 'EXPENSE', '#f43f5e', 'user',          TRUE),
(gen_random_uuid(), NULL, 'Other Expense', 'EXPENSE', '#94a3b8', 'more-horizontal', TRUE);
