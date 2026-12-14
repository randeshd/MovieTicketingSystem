# ABC Cinema - Movie Ticketing System

Java Swing desktop application with a MySQL database for a single-hall cinema.
Supports three roles: Customer, Cashier, and Manager.

## Features

- **Customer:** register, log in, switch between Now showing and Upcoming movies, open a details window (genre, runtime, director, cast and roles, IMDb, and released/releases-on date), pick a date and then a showtime, choose seats (up to 10), pre-order an upcoming film when it has a show in the next 2 weeks, choose Full or Half tickets, pay by card (number, name, and CVN) within a 5-minute seat hold, and get a booking reference. Under-18 customers cannot book 18+ movies.
- **Cashier:** sell walk-in tickets by choosing a movie, a date, and a showtime (today's date is shown beside the filters), take cash with change or card, search online bookings by reference, and print tickets once.
- **Manager:** add/edit/delete/archive movies with poster, release date, director, IMDb rating, and cast (each title must be unique), schedule showtimes inside the next 2 weeks (09:00 to 22:30 with a 15-minute gap), manage staff, view sales reports and download them as PDF, and set the half-ticket percentage.

## Quick Start

See `SETUP.md` for full setup steps.

1. Run `database/schema.sql` and `database/sample-data.sql` in MySQL Workbench.
2. Update `db.properties` (next to `pom.xml`) with your MySQL username and password.
3. Open the project in NetBeans, Clean and Build, and run `com.movieticketing.MovieTicketingSystem`.

## Sample Accounts (Password: `Password@123`)

The database starts with these three logins only. Add movies, posters, and showtimes from the manager screen.

| Email | Role | Name |
|---|---|---|
| manager@abccinema.lk | Manager | Nethmi Rajapaksha |
| cashier@abccinema.lk | Cashier | Kasun Silva |
| sanduni@gmail.com | Customer | Sanduni Fernando |
