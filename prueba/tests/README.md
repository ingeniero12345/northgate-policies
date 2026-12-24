# Tests

The tests live next to the code they check, so each project runs with its standard command:

- Backend: `prueba/src/backend/src/test/java`. `CalculationsTest` covers premiums, terms and proration without starting the application. `ApiTest` covers the acceptance criteria over HTTP with a real in-memory database and a clock the tests can move.
- Frontend: `prueba/src/frontend/src/app/**/*.spec.ts`. They cover the translation of API errors and the quote form.

The commands are in the root README.
