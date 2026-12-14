-- run schema.sql first
-- three logins only. password for each account: Password@123
-- movies, showtimes, and bookings are left empty so they can be added in the app

USE movie_ticketing;

INSERT INTO users (user_id, name, email, password_hash, role, is_active) VALUES
  (1, 'Nethmi Rajapaksha', 'manager@abccinema.lk',
   'kSqJ5UVHERXoxVi7SxxuSA==:p9RwFz7hZGCqKkYss7bLXT/RS6INSidcJNq0dD7lYAc=', 'MANAGER', TRUE),
  (2, 'Kasun Silva', 'cashier@abccinema.lk',
   'fArdOnC6+pnGkbqc35KAMw==:RGkZDnNRDYAlU5nQuETC/Y1ovPSge3HFXunNp0lfckM=', 'CASHIER', TRUE),
  (3, 'Sanduni Fernando', 'sanduni@gmail.com',
   'Iju+UMnNgrFtXkpm2yZ2rQ==:dJXQm2XwbtUY5Sb155c31QbzZCBv04FCfnbsyqUNpQw=', 'CUSTOMER', TRUE);

INSERT INTO managers (manager_id, user_id) VALUES (1, 1);

INSERT INTO cashiers (cashier_id, user_id) VALUES (1, 2);

INSERT INTO customers (customer_id, user_id, nic, phone, date_of_birth) VALUES
  (1, 3, '199804512345', '0774567890', '1998-04-15');
