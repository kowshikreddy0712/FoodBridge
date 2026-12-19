# FoodBridge — Frontend Implementation Report

**Project:** FoodBridge — Intelligent Food Rescue & Redistribution Platform  
**Scope:** React single-page application (`frontend/`)  
**Report date:** 19 December 2026  
**Build status:** Passing (`npm.cmd run build`, 547 modules transformed, Vite 6.4.6)

---

## 1. Executive Summary

The FoodBridge frontend is a role-aware React 18 single-page application that exposes the platform's full rescue workflow to three user groups: **Donors**, **Recipients (NGOs/community kitchens)**, and **Volunteers**. It is built with Vite 6, React Router 6, Axios, Recharts, and Leaflet, and styled with the custom **Harvest** design system supporting light and dark themes.

The interface covers public storytelling, authentication, organization verification, surplus listings and reservations, demand and community-kitchen coordination, volunteer sourcing and route planning, a live Hunger Map, two-party handover verification, Digital Food Passport lookup, notifications, waste diversion, impact reporting, and NGO feedback with homepage testimonials.

**At a glance**

| Metric | Value |
|---|---|
| Page modules | 19 |
| Reusable components | 11 |
| React contexts | 3 (Auth, Theme, Toast) |
| API modules | 2 (`client.js`, `feedbackApi.js`) |
| Application routes | 19 + wildcard fallback |
| Production build | Passing — 547 modules |
| Main JS bundle | 255.32 kB (85.87 kB gzip) |
| Global CSS bundle | 100.65 kB (17.67 kB gzip) |
| Automated frontend tests | Not configured; verified by production build and manual/integration coverage |

---

## 2. Technology Stack

| Layer | Choice | Purpose |
|---|---|---|
| UI runtime | React 18.3 | Component model and concurrent-ready rendering |
| Build tool | Vite 6.0 | Fast dev server and optimized production bundling |
| Routing | React Router DOM 6.28 | Client-side routing, lazy pages, guarded routes |
| HTTP client | Axios 1.7 | API calls, JWT attachment, refresh rotation, error normalization |
| Maps | Leaflet 1.9 | Hunger Map tiles, markers, zone overlays |
| Charts | Recharts 2.15 | Impact dashboard visualizations |
| Styling | Custom CSS + CSS variables | Harvest design system with light/dark tokens |
| State | React Context + local hooks | Auth session, theme, toast notifications |

No UI component library or CSS framework is used; layout, components, icons, and theming are project-owned. This keeps the visual identity consistent and avoids runtime bloat.

---

## 3. Architecture

### 3.1 Application shell

`src/main.jsx` mounts `<App />` and loads `index.css` (legacy base) followed by `theme.css` (Harvest design system and feature styles).

`src/App.jsx` composes the provider hierarchy:

```text
ThemeProvider
  └─ ToastProvider
       └─ AuthProvider
            └─ BrowserRouter
                 ├─ ScrollToTop
                 ├─ Skip-to-content link
                 ├─ Navbar
                 ├─ <main id="main-content">
                 │    └─ Suspense + Routes
                 └─ Footer
```

Key shell behaviours:

- **Lazy page loading** — every page is loaded through `React.lazy` and wrapped in `Suspense`, with a skeleton `PageFallback` while chunks download.
- **Route protection** — `ProtectedRoute` waits for auth initialization, redirects unauthenticated users to `/auth`, and enforces role allow-lists where a route is role-specific.
- **Scroll restoration** — `ScrollToTop` resets scroll position on route change.
- **Accessibility entry point** — a `.skip-link` jumps to `#main-content`; `<main>` is focusable with `tabIndex={-1}`.
- **Wildcard handling** — unknown paths redirect to the landing page.

### 3.2 Directory structure

```text
frontend/
├─ package.json
├─ vite.config.js
└─ src/
   ├─ main.jsx
   ├─ App.jsx
   ├─ index.css              # Base styles and legacy primitives
   ├─ theme.css              # Harvest design system + page/component styles
   ├─ api/
   │  ├─ client.js           # Axios instance, JWT refresh queue, error extraction
   │  └─ feedbackApi.js      # NGO feedback + public testimonials calls
   ├─ context/
   │  ├─ AuthContext.jsx     # User, organization, auth actions
   │  ├─ ThemeContext.jsx    # Light/dark theme persistence
   │  └─ ToastContext.jsx    # Global toast notifications
   ├─ components/            # 11 reusable UI components
   ├─ pages/                 # 19 route-level page modules
   └─ utils/
      └─ foodMedia.js        # Category image fallback + countdown formatting
```

### 3.3 API and authentication layer

`src/api/client.js` centralizes all network behaviour:

- Base URL comes from `VITE_API_BASE_URL` and defaults to `/api`.
- Request interceptor reads `fb_access_token` from `localStorage` and sets `Authorization: Bearer …`.
- Response interceptor handles `401` responses by calling `/auth/refresh` with the stored refresh token, deduplicating concurrent refreshes with a shared `refreshPromise`, updating both tokens, and replaying the original request once.
- Failed refresh clears stored tokens; login/refresh endpoints are excluded from retry loops.
- `extractErrorMessage(err)` normalizes backend validation arrays, `ProblemDetail` (`detail`/`title`), and network failures into user-facing messages.

`AuthContext` performs session bootstrap through `GET /auth/me`, exposes `login`, `register`, `logout`, and `refreshMe`, and stores the current user and organization record. Logout revokes the refresh token when possible before clearing local storage.

### 3.4 State and data flow

- **Server data** is fetched per page with local `useEffect` loads and refreshed explicitly after mutations.
- **Auth session** is global and drives navigation, role-based route guards, verification banners, and organization-scoped actions.
- **Theme** is stored in `localStorage` under `fb_theme` and applied through `data-theme="light|dark"` on `<html>`; system preference is used as the initial fallback.
- **Toasts** provide cross-page feedback for successful or failed actions; inline errors and `aria-live` regions cover form-level feedback.

---

## 4. Design System — "Harvest"

The UI was rebuilt around the **Harvest** design system in `src/theme.css`, inspired by warm food-service hospitality and a modern climate-tech product.

### 4.1 Visual language

- **Light theme:** porcelain/cream surfaces (`#f7f5ef`, `#ffffff`), deep emerald brand (`#0e7a4f`), terracotta accent (`#c8622c`), and forest ink (`#12211a`).
- **Dark theme:** forest obsidian backgrounds (`#0a120e`, `#111c17`), bright emerald (`#37c98c`), warm coral accent (`#f08a54`), and soft mint text (`#e9f2ec`).
- **Typography:** Manrope for display/headings and Plus Jakarta Sans for body/UI, with a clear type hierarchy, compact eyebrow labels, and readable line lengths.
- **Shape and elevation:** generous rounded corners, layered soft shadows, glassy headers, gradient glows, and photographic hero imagery.
- **Motion:** subtle page entrance animation and staggered card reveals, with `prefers-reduced-motion` support disabling transitions/animations.

### 4.2 Token architecture

CSS custom properties under `:root`, `html[data-theme='light']`, and `html[data-theme='dark']` define:

- Brand, accent, background, surface, text, line, and overlay colours
- Semantic states: success, warning, danger, info (foreground + background)
- Legacy `--fb-*` bridge tokens (`--fb-forest`, `--fb-cream`, `--fb-ink`, etc.) so older inline styles remain compatible
- Radii (`--fb-radius`, `--fb-radius-sm`, `--fb-radius-lg`), shadows, and header/scrim colours

The bridge tokens were a deliberate migration strategy: the application could be fully restyled without rewriting every page's markup at once.

### 4.3 Core primitives

- `.fb-container` — consistent 1180px content column
- `.fb-page`, `.section`, `.section-alt` — page and section rhythm
- `.fb-eyebrow`, `.section-title`, `.section-lead` — editorial section headers
- `.fb-btn` variants (primary, outline, accent, danger, small) with disabled/loading states
- `.panel`, `.fb-label`, `.fb-field`, `.fb-input`, `.fb-textarea`, `.fb-select` — form and card surfaces
- `.fb-pill`, `.fb-skeleton`, `.empty-state`, `.notice`, `.chip`, `.tabs`
- Reusable React primitives: `Icon`, `PageHeader`, `StatusBadge`, `ConfirmDialog`, `FeedbackStars`

### 4.4 Responsive behaviour

The layout adapts across desktop, tablet, and mobile through breakpoints at 1080px, 920px, 680px, and 520px:

- Navigation collapses into a mobile drawer.
- Hero, card grids, dashboards, forms, and tables reflow into single-column layouts.
- Map and dashboard panels stack; controls become full-width.
- `overflow-x: hidden` and flexible grids prevent horizontal page overflow.

### 4.5 Accessibility measures

- Semantic landmarks (`<header>`, `<nav>`, `<main>`, `<footer>`) and section labelling with `aria-labelledby`.
- Skip-to-content link and `:focus-visible` outlines on interactive controls.
- `aria-live` regions for form status, counters, and validation messages.
- Dialog semantics on confirmations and mobile navigation.
- Reduced-motion media query, sufficient colour contrast, and title/aria-label usage on icon-only buttons.

---

## 5. Routes and Page Inventory

| Route | Access | Page | Core capability |
|---|---|---|---|
| `/` | Public | `LandingPage` | Product story, live public metrics, surplus feed, workflow, SDG impact, testimonials |
| `/auth` | Public | `AuthPage` | Login and multi-role registration |
| `/donor` | Donor | `DonorDashboard` | Publish/manage surplus listings, view reservations, pickup slots, allocation recommendations, passport links, verification banner |
| `/waste-diversion` | Donor | `WasteDiversionPage` | Browse waste facilities and record diverted waste |
| `/events` | Authenticated | `EventsPage` | Event rescue planning, surplus confirmation, publishing event listings |
| `/discover` | Recipient | `RecipientDiscovery` | Surplus marketplace, filters, reservations, pickup scheduling, NGO feedback form |
| `/smart-discovery` | Recipient | `SmartDiscoveryPage` | Ranked restaurant/donor leads from demand shortfall scoring |
| `/kitchen` | Recipient | `CommunityKitchenPage` | NightBridge: capabilities, receipts, inspections, partnerships, transfers |
| `/sourcing` | Volunteer | `VolunteerSourcingPage` | Volunteer profile/identity, business prospects, visits, stock checks |
| `/routes` | Volunteer | `VolunteerRoutePage` | Pickup-before-delivery route optimization and stop details |
| `/requests` | Authenticated | `FoodRequestsPage` | Food requests, donor offers, accept offers, cross-region escalation |
| `/availability` | Authenticated | `AvailabilityPage` | Organization receiving windows, overrides, volunteer shifts |
| `/hunger-map` | Authenticated | `HungerMapPage` | Leaflet map with need reports, zones, filters, focus-on-map, report creation |
| `/listings/:id` | Authenticated | `ListingDetailsPage` | Listing details, reserve flow, related metadata, passport link |
| `/pickups` | Authenticated | `PickupsPage` | Pickup queue, accept/cancel assignment, collection proof, backup opportunities |
| `/pickups/:id/verify` | Authenticated | `HandoverVerificationPage` | Two-party handover verification, evidence upload, discrepancy handling |
| `/passport/:reference` | Authenticated | `FoodPassportPage` | Digital Food Passport lookup and QR display |
| `/impact` | Donor, Recipient | `ImpactDashboard` | Verified impact metrics, charts, date filters, CSV export |
| `/notifications` | Authenticated | `NotificationsPage` | Notification list, mark-one-read, mark-all-read |

**Access summary:** Donors receive donor operations plus events and waste diversion; recipients receive marketplace, smart discovery, and community kitchen tools; volunteers receive sourcing, routes, and task-oriented pickups; all authenticated roles share requests, availability, Hunger Map, notifications, and pickup workflows. Impact reporting is intentionally limited to Donors and Recipients.

---

## 6. Key Functional Areas

### 6.1 Public experience and landing page

The landing page is the visual centrepiece of the product:

- **Hero** with headline, primary calls to action, trust markers, photography, live-network card, and zero-double-booking guarantee.
- **Public metrics strip** populated from `GET /public/overview`.
- **How it works** four-step workflow and role-based feature cards.
- **Live surplus feed** of currently available listings, with graceful handling when no data is available.
- **SDG impact section** explaining verified-only measurement (SDG 2, 12, 13, 17).
- **"What Our NGO Partners Say"** dynamic testimonial grid powered by `GET /feedback/public?page=0&size=6`.

No testimonials are hardcoded in the frontend; the six homepage cards come from consenting approved NGO organizations seeded in the backend.

### 6.2 Authentication and onboarding

- `AuthPage` supports login and registration, including role selection for Donor, Recipient, and Volunteer.
- `OrganizationVerificationBanner` supports organization verification submission and reflects organization status.
- Unauthenticated users are redirected from protected pages to `/auth`; unauthorized roles are redirected back to the landing page.

### 6.3 Donor workspace

`DonorDashboard` is a full operations view combining:

- Listing creation with quantity, unit, category, expiry, storage, allergen/description data, and photo reference handling.
- Active listing management, cancellation, and status visibility.
- Reservation overview with pickup-slot updates.
- Allocation recommendations for splitting surplus among recipients.
- Volunteer visibility and impact summary integration.
- Direct links to listing details, passport records, event rescue, and waste diversion.

### 6.4 Recipient and NGO workspace

- **Marketplace (`RecipientDiscovery`)** supports search/filter parameters, listing cards with countdowns and images, reservation creation, pickup-slot updates, cancellation, and embedded organization feedback form at the bottom.
- **Smart Discovery** turns demand shortfall signals into ranked donor leads with explainable scoring context.
- **NightBridge (`CommunityKitchenPage`)** manages kitchen availability, receiving capabilities, receipts, inspections, partner NGOs, and transfers.
- **NGO Feedback** lets approved recipient organizations submit one feedback record, edit it, toggle homepage consent, or delete it.

### 6.5 Volunteer workspace

- **Sourcing & ID** includes volunteer profile and identity code, prospective business outreach, visit scheduling/recording, and stock checks.
- **Route Optimizer** requests optimized stop ordering and displays route legibility for pickup-before-delivery constraints.
- **Pickups / My Tasks** supports accepting assignments, confirming collection with evidence, cancellation justification, and claiming backup opportunities.
- **Hunger Map** gives volunteers and other roles a live geographic view of community need.

### 6.6 Shared operational features

- **Food requests** with multi-role interaction: recipients create requests and view donor offers; donors/volunteers/recipients can participate according to backend authorization; cross-region escalation is surfaced in UI.
- **Availability** for organization receiving windows, date-specific overrides, and volunteer shifts.
- **Handover verification** with donor/recipient quantity confirmation, discrepancy notes, and multipart evidence upload.
- **Digital Food Passport** with opaque reference, chain-of-custody presentation, and QR endpoint consumed as text/SVG data.
- **Notifications** with unread indicator in the navbar, paginated list, per-item and bulk read actions.
- **Impact dashboard** with date filtering, verified-metric visualizations, and CSV export using blob download.

### 6.7 NGO feedback and testimonials

| Endpoint | Frontend consumer | Notes |
|---|---|---|
| `GET /feedback/public?page=&size=` | `TestimonialsSection` | Public, paginated, consenting approved NGOs only |
| `GET /feedback/me` | `NgoFeedbackForm` | `404` normalized to `null` as "no feedback yet" |
| `POST /feedback` | `NgoFeedbackForm` | Create first feedback; duplicate returns `409` |
| `PUT /feedback/me` | `NgoFeedbackForm` | Edit existing record |
| `DELETE /feedback/me` | `NgoFeedbackForm` | Confirmed through `ConfirmDialog` |

Form rules enforced in UI and backend: approved recipient organization only, star rating 1–5, trimmed message 1–300 characters, live character counter, explicit homepage consent opt-in (default off), plain-text display in testimonial cards, loading skeletons, empty/error/retry states, and toast feedback.

---

## 7. Backend API Surface Used by the Frontend

| Domain | Representative endpoints |
|---|---|
| Authentication | `/auth/login`, `/auth/register`, `/auth/refresh`, `/auth/logout`, `/auth/me` |
| Public landing | `/public/overview`, `/listings` (public feed), `/feedback/public` |
| Listings | `/listings`, `/listings/{id}`, `/listings/{id}/cancel`, `/listings/{id}/allocation-recommendations`, `/listings/{id}/passport` |
| Reservations | `/reservations`, `/reservations/{id}/pickup-slot`, `/reservations/{id}/cancel` |
| Volunteers & pickups | `/volunteers`, `/volunteers/me/profile`, `/volunteers/me/shifts`, `/volunteers/me/routes`, `/pickups`, `/pickups/{id}/verify`, `/pickups/{id}/evidence`, `/pickups/{id}/accept`, `/pickups/{id}/confirm-collection`, `/pickups/backup-opportunities` |
| Requests | `/requests`, `/requests/{id}/offers`, offers accept, cross-region escalation |
| Hunger Map | `/need-reports`, `/need-reports/{id}/address` |
| Kitchen bridge | `/kitchens/available`, `/kitchens/me/dashboard`, capabilities, receipts, inspections, partnerships, transfers |
| Availability | `/organizations/me/availability`, overrides, `/volunteers/me/shifts` |
| Events & waste | `/events`, event surplus confirmation/publish, `/waste-facilities`, `/waste-diversions` |
| Discovery | `/discovery/restaurants`, `/sourcing/prospects`, `/sourcing/visits`, `/sourcing/stock` |
| Passport & reports | `/food-passports/{reference}`, `/food-passports/{reference}/qr`, `/reports/impact`, `/reports/impact/export` |
| Notifications | `/notifications`, `/notifications/{id}/read`, `/notifications/read-all` |
| Organization & feedback | `/organizations/me/verify`, `/feedback` endpoints |

All calls share the Axios client, bearer-token handling, refresh retry, and normalized error extraction.

---

## 8. Production Build and Verification

### 8.1 Build command and result

Executed from `frontend/`:

```powershell
npm.cmd run build
```

Result:

```text
vite v6.4.6 building for production...
✓ 547 modules transformed.
✓ built in 14.22s
```

### 8.2 Output highlights

| Artifact | Size | Gzip |
|---|---|---|
| `index.html` | 1.79 kB | 0.92 kB |
| `assets/index-*.css` | 100.65 kB | 17.67 kB |
| `assets/index-*.js` (app core) | 255.32 kB | 85.87 kB |
| `assets/leaflet-*.js` | 149.65 kB | 43.40 kB |
| `assets/leaflet-*.css` | 15.61 kB | 6.46 kB |
| `assets/ImpactDashboard-*.js` | 403.42 kB | 110.88 kB |
| Page chunks | 0.55–17.33 kB each | 0.29–4.76 kB each |

The build confirms all imports resolve, JSX compiles, CSS is processed, and Vite code-splits route pages into separate chunks.

### 8.3 Verification coverage

- Production build passes with zero errors.
- Backend integration suite covers the API contracts consumed by the frontend (20 tests run, 0 failures, 0 errors, 1 skipped as of this report).
- Manual flows validated during development: landing public data, login/session, role navigation, donor listing lifecycle, recipient discovery and feedback, volunteer routes, Hunger Map, notifications, and testimonials.
- Frontend automated tests are not yet configured in `package.json`; there are no lint or formatting scripts either.

---

## 9. Strengths, Limitations and Recommendations

### Strengths

1. **Complete workflow coverage** across all three roles with consistent visual language.
2. **Production build passes** and pages are route-level code split.
3. **Centralized API client** with refresh-token rotation and error normalization.
4. **Design system maturity:** tokenized light/dark themes, legacy token bridge, responsive layout, reduced-motion and focus-visible support.
5. **Trust-oriented UX:** expiry countdowns, verification status, consent-based testimonials, explicit confirmation dialogs, and clear loading/empty/error states.
6. **Public storytelling** backed by real APIs rather than static content.

### Limitations

1. No frontend unit, component, or end-to-end test suite; confidence relies on build + backend integration tests + manual QA.
2. `ImpactDashboard` chunk is large (403 kB) due to charting; it is already route-lazy, but can be reduced further.
3. Fallback food images depend on external Unsplash URLs.
4. No offline/PWA support, i18n, analytics, or client error monitoring.
5. No automated accessibility audit or visual-regression checks.
6. Notification unread badge is refreshed on load/actions rather than pushed in real time.

### Recommended next steps

| Priority | Recommendation | Benefit |
|---|---|---|
| High | Add Vitest + React Testing Library for forms, route guards, API helpers; add Playwright smoke tests for key role journeys | Prevent regressions |
| High | Add ESLint + Prettier scripts | Consistent code quality |
| Medium | Dynamically import Recharts components or replace heavy charts if dashboard grows | Smaller impact chunk |
| Medium | Self-host or proxy fallback food imagery | Offline/network resilience |
| Medium | Run axe-core checks in CI | Accessibility assurance |
| Low | Add server-state cache (e.g., React Query) as real-time usage grows | Fewer duplicate fetches |
| Low | Add PWA shell / i18n / monitoring when piloting with real kitchens | Field readiness |

---

## 10. Presentation Summary (Slide-Ready)

> **Frontend:** A complete React 18 + Vite 6 SPA with 19 lazy-loaded pages, 11 shared components, and the custom Harvest design system in light and dark modes. It gives Donors, NGOs, and Volunteers focused workspaces across listings, reservations, requests, availability, Hunger Map, pickups, handover verification, Food Passport, waste diversion, impact dashboards, and consent-based NGO testimonials. Authentication uses JWT with automatic refresh rotation; the production build passes with 547 modules and route-level code splitting. Next step: automated frontend testing, linting, and accessibility audits for pilot readiness.

---

*End of report.*
