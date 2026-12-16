# Smart Library Management System (Java Spring Boot version)

Navy Blue + Gold design · Java 17 · Spring Boot 3 · Thymeleaf · HTML/CSS/JavaScript · SQLite

This is the Java version of your Flask project. Your original Python project was **not changed**.
The database here (`data/library.db`) is a **copy** of your original `library.db`.

---------------------------------------------------------------------

## 1. Setup on Windows (one time)

1. Install **JDK 17 or newer** (for example Eclipse Temurin: https://adoptium.net).
2. Install **Apache Maven** (https://maven.apache.org/download.cgi - unzip it and add its `bin` folder to PATH).
3. Open **Command Prompt** and check both tools:

```
java -version
mvn -version
```

Both must print a version (Java must say 17 or higher). If `mvn` is "not recognized", Maven's `bin`
folder is not in PATH yet - close and reopen Command Prompt after adding it.

## 2. Run the application

```
cd C:\path\to\SmartLibrary-Java
start.bat
```

`start.bat` asks for your **admin email** and **admin password**, then runs `mvn spring-boot:run`.
The first start downloads libraries from the internet (a few minutes). When you see
`Started SmartLibraryApplication`, open:

* Home page:        http://localhost:8080
* Student login:    http://localhost:8080/login
* Admin login:      http://localhost:8080/admin/login

Stop the server with `Ctrl+C`.

### Doing the same by hand (without start.bat)

```
cd C:\path\to\SmartLibrary-Java
set SMARTLIB_ADMIN_EMAIL=you@example.com
set SMARTLIB_ADMIN_PASSWORD=YourStrongPassword
mvn spring-boot:run
```

## 3. Your own admin account

* Your email/password are given to the app only through the two environment variables above - they are
  **not** written in any source file. In the database the password is stored as a BCrypt hash.
* On every start, if the variables are set: the admin account is created (or its password updated).
* To **change the admin password later**, start again with a new `SMARTLIB_ADMIN_PASSWORD`.
* When your own admin is set up, the old demo admin (`admin@library.com`) is **removed automatically**.
  If you start without setting the variables, the demo admin still works (and a warning is printed).
* Rules: valid email, password 8-64 characters. If your email already belongs to a *student* account the
  app refuses (choose another email).
* Students can never become admins: the registration form has no role field and the server always sets "student".

## 4. What changed (simple explanation)

| Old (Flask)                      | New (Java)                                              |
|----------------------------------|---------------------------------------------------------|
| `app.py` (all routes)            | `controller/` (pages) + `service/` (rules) + `repository/` (SQL) |
| Jinja templates                  | Thymeleaf templates in `src/main/resources/templates`   |
| `static/style.css`               | `static/css/main.css`, `static/js/app.js`, `carousel.js`|
| `library.db` (SQLite)            | same tables, copy in `data/library.db`                  |
| werkzeug password hashes         | still accepted; upgraded to BCrypt automatically at login |
| `fix_database.py`, `test_flask.py` | not needed (`DatabaseMigration.java` checks the DB safely at startup) |

### Fixes and improvements you asked for
* **Admin login** with your own credentials, password hashing, roles (`ADMIN`/`STUDENT`), separate login pages,
  clear messages ("no account with that email", "wrong password", "use the other login page").
* **Remove Member** now works. Why it failed before: the old code silently refused to delete anyone who still
  had a borrowed book and never told you. Now: confirmation pop-up -> `POST /admin/members/remove` with the
  member's id -> a green or red message. If the member still has books you can tick *"Also mark their borrowed
  books as returned"*. Admin accounts can never be removed. Waiting-list rows are deleted and any copy held for
  that member goes to the next student. **Transaction history is kept** (shown as "Removed member").
* **Eye icon** on Student Login, Admin Login, Registration (and Admin "Add member"). The typed text is never cleared.
* **Add member** (admin) is new - the old app had no such page.
* Extras: student **History** page, admin can **mark a loan returned**, student can **leave a "ready" waiting-list
  entry** (the held copy then goes to the next student), logout is now a safe POST button.

### Behaviour kept from the old app
* FIFO waiting list (oldest waiting student gets the next returned copy, held until they press Borrow).
* Recommendations: categories of books you borrowed before -> other books from those categories
  (most recent category first). **This is a simple rule, not machine learning.**
* Search by title/author/category; availability checking; dashboards and statistics.

## 5. Project structure

```
SmartLibrary-Java/
├─ pom.xml                       libraries (Spring Boot, Thymeleaf, Security, SQLite, BouncyCastle)
├─ start.bat                     Windows starter (asks for admin email/password)
├─ data/library.db               COPY of your original database
└─ src/main/
   ├─ java/com/smartlibrary/
   │  ├─ SmartLibraryApplication.java        starts the app
   │  ├─ config/       SecurityConfig (who may open what), password encoder, admin setup, DB check
   │  ├─ controller/   PublicController, StudentController, AdminController (URLs <-> pages)
   │  ├─ service/      LibraryService (borrow/return/FIFO), BookService, MemberService, RecommendationService
   │  ├─ repository/   SQL for users, books, transactions, waitlist (only ? parameters)
   │  ├─ model/        plain data classes
   │  └─ util/         WerkzeugPasswordHasher (reads old Flask passwords), DateText, SqlText
   └─ resources/
      ├─ application.properties
      ├─ templates/    index, login, register, fragments/, student/, admin/, error
      └─ static/       css/main.css · js/app.js, carousel.js · images/shelf.svg, logo.svg
```

## 6. How frontend, Java and SQLite talk to each other

1. The browser asks for a URL, e.g. `GET /books`.
2. **Spring Security** checks the login session and role (student pages need STUDENT, `/admin/**` needs ADMIN).
3. A **controller** method (`StudentController.books`) runs. It asks a **service** for the data.
4. The service calls a **repository**, which runs SQL (`SELECT ... WHERE title LIKE ?`) on **SQLite** through JDBC.
5. The controller puts the results in a "model" and returns a template name (`student/books`).
6. **Thymeleaf** fills the HTML template with the data and sends finished HTML to the browser.
7. Buttons are real HTML forms (`POST /borrow/3`). Every form carries a hidden CSRF token; the controller calls the
   service inside a database *transaction* (all changes happen together or not at all), then redirects back with
   a green/red message.
8. `app.js` only adds comfort (eye button, pop-up confirmations, menus, animation). All real work happens in Java.

## 7. URL list

Student: `/dashboard` `/books` `/my-books` `/history` `/waitlist` `/recommendations` `/profile`
(actions: `POST /borrow/{id}` `/return/{id}` `/join-waitlist/{id}` `/claim-waitlist/{id}` `/cancel-waitlist/{id}`)

Admin: `/admin` `/admin/books` `/admin/books/new` `/admin/books/{id}/edit` `POST /admin/books/delete`
`/admin/members` `/admin/members/new` `POST /admin/members/remove` `/admin/transactions`
`POST /admin/transactions/{id}/return`

## 8. Testing checklist (please tick these on your computer)

Start-up
- [ ] `mvn spring-boot:run` ends with `Started SmartLibraryApplication` and no red errors.
- [ ] Log shows `Database check finished` and `Admin account created for ...` (or `... is ready`).

Home page
- [ ] "Discover Your Next Favourite Book" hero, books float gently, hover over the books area moves them slightly.
- [ ] Featured books and categories show your real data; Login / Register buttons work.
- [ ] Turn on "reduce motion" in Windows -> animations stop.

Authentication
- [ ] Student login with an **existing** student and their **old password** works.
- [ ] After that login, `data/library.db` -> that user's password now starts with `$2` (upgraded).
- [ ] Wrong password / unknown email / admin account on student page show the correct messages.
- [ ] Admin login with **your** email + password works; student account on admin page is refused.
- [ ] While logged in as student, opening http://localhost:8080/admin sends you to the student dashboard.
- [ ] Register a new student -> can log in; cannot reach `/admin`.
- [ ] Eye button on Student Login, Admin Login and Register shows/hides the password and keeps the text.
- [ ] Log out works (button in top bar / sidebar).

Student features
- [ ] Dashboard: welcome, 4 statistics, borrowed cards, waiting list, recent activity, recommendations, available books.
- [ ] Books: search, category chips, Borrow, Join Waitlist (when no copy), badge changes after borrowing.
- [ ] My Books: Return works; History shows the transaction.
- [ ] Waiting list: join when out of stock; position shown; Leave list asks for confirmation.
- [ ] FIFO: return a book that two students wait for -> the first one shows "Ready" and can press Borrow now; the second cannot jump ahead.
- [ ] Recommendations carousel: arrows, swipe/drag, dots, keyboard arrows, selected card is highlighted, Borrow button works.
- [ ] Profile shows the registered details.

Admin features
- [ ] Dashboard numbers look right; sidebar works; on a phone-width window the menu button opens the sidebar.
- [ ] Add book, Edit book (try lowering copies below borrowed copies -> error), Delete book (confirmation; blocked if on loan).
- [ ] Add member -> new student can log in.
- [ ] **Remove member**: press Remove -> pop-up -> confirm -> green message and the row disappears.
- [ ] Remove a member who still has a borrowed book -> pop-up shows the checkbox; without it you get a red message and nothing changes.
- [ ] Removing yourself / another admin is impossible (no such button, and the server also refuses).
- [ ] Transactions: filter, search, "Mark returned".

## 9. Troubleshooting

* `release version 17 not supported` -> your JDK is older than 17. Install JDK 17+.
* `Port 8080 was already in use` -> close the other program, or run with `set SERVER_PORT=8081` first.
* `[SQLITE_BUSY] database is locked` -> close DB Browser for SQLite (or any tool that has the file open).
* Admin login fails -> read the start-up log for lines starting with `ADMIN SETUP`.
* Fonts look plain -> fonts load from Google Fonts; without internet the site uses fallback fonts (everything still works).
