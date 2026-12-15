# Sentilytics — IMDb review dashboard

A Java 21 / JavaFX desktop dashboard using `getGO007/IMDbCollection` on Hugging Face.

## Run

```sh
export SENTILYTICS_DB_USER=sqlit
export SENTILYTICS_DB_PASSWORD='<your MariaDB password>'
# Optional: defaults to jdbc:mariadb://127.0.0.1:3306/tp_sql
# export SENTILYTICS_DB_URL='jdbc:mariadb://127.0.0.1:3306/tp_sql'
mvn javafx:run
```

The initial 100 genuine source rows are bundled so the dashboard opens offline. **Load next 100** fetches additional pages asynchronously from the public dataset API. The source contains review text and integer ratings, not movie metadata. The interface distinguishes loaded rows from the full 60,459-row source snapshot.

Search review text, filter ratings or rating-based sentiment, and double-click a review (or press Enter) to read it. Metrics and charts reflect the filtered loaded sample. Export CSV saves those filtered rows. Sentiment means negative 1–3, mixed 4–6, positive 7–10; it is not model-generated text sentiment.

## Verify

```sh
mvn test
```

Source: https://huggingface.co/datasets/getGO007/IMDbCollection

The bundled snapshot was retrieved on 2026-12-04 using the requested `/rows` API (offset 0, length 100). Network errors preserve existing rows and allow retrying. MariaDB is required for authentication; no AI API key is required.

## Accounts and database

Use **Create an account** on the opening screen, then sign in with your email and password. The dashboard is available after successful authentication; **Sign out** returns to the login screen. Accounts persist across app restarts. Passwords require 12–256 characters and are stored as salted PBKDF2-HMAC-SHA256 hashes (600,000 iterations). SQL uses prepared statements. No shared demo password is installed.

The configured database must already exist. Its user needs CREATE, REFERENCES, SELECT and INSERT permissions. The app applies `src/main/resources/db/schema.sql` on account operations, creating `app_users` and `auth_events` if absent. Registration inserts the user and a REGISTER event in one transaction; successful login inserts a SIGN_IN event. Database errors remain on the login screen and allow retrying. Credentials are supplied through the environment, not source code.

This is a desktop application using direct JDBC and a local in-memory login session, intended for a trusted local database. A distributed deployment should put authentication and database access behind a server. The UI delays retries after five failed submissions; this is a local UI delay, not server-enforced rate limiting.

## Statistical charts

The white and grey dashboard includes a 1–10 rating histogram, circular sentiment chart, fitted normal density curve with mean and population standard deviation, and a scatter plot of rating against review word count. All charts follow the current filters. The continuous normal model is for comparison: bounded, discrete ratings are not assumed to be normally distributed. Empty samples and zero-variance ratings display an explanation instead of an invalid curve. Chart tooltips expose counts and individual review measurements.

Optional integration checks (use a disposable database with DELETE permission for test cleanup):

```sh
SENTILYTICS_TEST_DATABASE=true mvn -Dtest=AuthDatabaseTest test
SENTILYTICS_TEST_UI=true xvfb-run -a mvn -Dtest=DashboardViewTest test
```

Local launches may use `database.properties` in the project directory with `url`, `user`, and `password` entries. This file is Git-ignored; environment variables take precedence. Run Maven from the project directory.
