# Progress (section numbers refer to the build prompt)

## Verification
- Ran: pricing rules (7 assertions, plain Java); frontend syntax and local import check (TypeScript transpiler).
- NOT run: Maven build, JUnit tests, Vite build, the application, the database schema. No package registry or MySQL was reachable.
- Expect some compile or startup errors on first run. Versions for Spring Boot 4.2 starters need confirming.

## Written (unverified)
| § | Area | Notes |
|---|------|-------|
| 2,3 | Register, email OTP, login, refresh, reset, roles, superadmin seed, suspension | no resend cooldown message for reset |
| 4 | Navbar, Home, Login, Register, Forgot, 403, 404 | |
| 5 | Sell, approval, Buy, details, reservation and expiry | edit/resubmit has API only, no screen |
| 7 | Rental listing, approval, browse, booking, overlap lock, returns, reminders, overdue | no duration filter; admin cannot change listing status after review |
| 8 | UPI and cash payments, verification, payouts | no refunds |
| 10 | Admin creates appointments | no change requests |
| 12 | Stored notifications, unread count, mark read | not real time |
| 14 | Full schema for all tables | |

## Remaining
1. First build: `mvn test`, `npm run build`, start against MySQL, fix errors.
2. §6 Bargaining and chat (STOMP, participant checks).
3. §9 Workbook printing (PDFBox dependency, upload checks, bill, statuses). Only price rules and tables exist.
4. §10 Change requests and suggested times; workbook collection appointments.
5. §11 Profile editing, photo, email/mobile re-verification; mobile OTP behind an SMS interface.
6. §12 WebSocket delivery; remaining events (appointment changes, workbook).
7. §13 Statistics, activity log screen, admin list, archive/change status, other settings (binding options, file sizes, processing time, locations, reminder timing, notifications).
8. §8 Refunds. §4/§16 toasts exist; featured items, popular rentals, statistics, dark mode are missing.
9. §15 Swagger/OpenAPI and API documentation.
10. §17 Security review; no rate limit beyond auth; forgot-password cooldown can reveal that an email exists.
11. §18 Integration tests 1-7 and both end-to-end runs; development demo data; lock files.
