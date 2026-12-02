DROP TABLE IF EXISTS has_account CASCADE;
DROP TABLE IF EXISTS account CASCADE;
DROP TABLE IF EXISTS bank_user CASCADE;

CREATE TABLE bank_user(
                          user_id SERIAL PRIMARY KEY,
                          username text NOT NULL,
                          password text NOT NULL,
                          fname text NOT NULL,
                          lname text NOT NULL,
                          user_type text DEFAULT 'customer' NOT NULL CHECK (user_type IN ('CUSTOMER', 'EMPLOYEE', 'ADMIN'))
);
CREATE TABLE account(
                        account_id SERIAL PRIMARY KEY,
                        status text NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'DENIED', 'CANCELLED')),
                        balance DOUBLE PRECISION DEFAULT 0.0 CHECK (balance >= 0.0) NOT NULL
);
CREATE TABLE has_account(
                            user_id SERIAL REFERENCES bank_user(user_id) ON DELETE CASCADE,
                            account_id SERIAL REFERENCES account(account_id) ON DELETE CASCADE,
                            PRIMARY KEY (user_id, account_id)
);

insert into bank_user (username, password, fname, lname, user_type) values ('customer1', 'password', 'customer', 'one', 'CUSTOMER');
insert into bank_user (username, password, fname, lname, user_type) values ('customer2', 'password', 'customer', 'two', 'CUSTOMER');
INSERT INTO bank_user (username, password, fname, lname, user_type) VALUES ('employee1', 'password', 'employeeFirstName', 'employeeLastName', 'EMPLOYEE');
INSERT INTO bank_user (username, password, fname, lname, user_type) VALUES ('admin1', 'password', 'adminFirstName', 'adminLastName', 'ADMIN');

select * from bank_user;