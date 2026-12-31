# iFIND BLUEPRINT - READ FIRST EVERY SESSION
Rule: No code change without reading this file, naming files affected, and testing neighboring flows after. Never ask founder to re-explain vision. Update this file after every fix.

## VISION
Real installed Android APK, not only web/PWA. Device owner installs, registers, iFIND becomes ALIVE on device, family/agent with owner permission can FIND device. Search = awake + transmit location.

## DESIGN
IFIND-BW-V1 black/white only. No old navy/cyan/gold. Compact portable blocks, no oversized messages.

## CORE FLOW - PERSONAL
1 Install APK first
2 Register: selfie + ID + phone type. One agreement/Terms = all permissions requested once. No repeated permission nagging after Allow.
3 Chairman/GM approval
4 iCODE 171XXXXXX generated, My Location alive immediately as proof before payment
5 Buy Bronze Key = activation to track/be tracked by family. Pay, upload receipt, Chairman/GM verify/approve
6 Share Name + iCODE with family/agent only
7 They search Name+iCODE, device wakes and transmits

## ROLES - LOCKED
Personal cannot enter Agent. Agent cannot enter Personal. Login portal choice working - DO NOT BREAK.
Legal page okay - DO NOT BREAK.## AGENT PORTAL
Verified/approved agents only. Agent tracks for individuals only with owner permission: owner provides iCODE + personal registered name. Name+iCODE must match, else no tracking and no track deducted. Subscription/tariff determines how many iCODEs/tracks agent can do, with expiry.

Agent Home redesign (not Personal copy):
Top: Agent name, AGENT ID, Verified, Tracks Left, Expiry
Main: TRACK FOR CUSTOMER - iCODE, Owner Registered Name, owner permission checkbox, TRACK NOW
Below: Recent Tracks, My Tariff/Buy Tracks, Agent Identity, Announcements, My Location small secondary
Never write TRACK ANY iCODE.

Register Customer by agent must work.
Confirm Agent must not black-screen.

## CHAIRMAN / GM
Approves registration and payments/receipts, assigns iCODE, tariff, tracks left, expiry, sets Key pricing in Supabase.

## KEYS / KEY SHOP
Bronze/Gold/Silver/Diamond prices must never show $0. Check Chairman pricing rows in Supabase. Compact display. Bundles, bank payment, receipt upload, Flutterwave/Paystack coming soon.

## SOS
Report becomes proper SOS, not only Report Incident.

## PROFILE
Edit My Details must edit and save. Feedback Telegram/Google Chat/Email compact.## FIX LIST - PENDING
1 Install page inside APK detect installed, show INSTALLED, no Add to Home Screen / NOT INSTALLED YET
2 Register update like Login, Personal/Agent clear
3 Location/notification permission once at registration/Terms, ALIVE token saved Supabase, no repeat nag
4 Confirm Agent black screen
5 Find loads then cuts/black screen
6 Keys compact + $0 pricing
7 Feedback compact
8 Agent Home redesign above
9 Register Customer broken
10 Report -> SOS
11 Edit My Details save

## FIXED / DO NOT BREAK
APK installs (newest extracted folder, restart helped), Login Personal/Agent, role lock, Legal.

## CHANGE RULES
One vertical fix at a time. Before edit: list files affected + dependencies searched. After edit: build, test fix + login both roles + home + find. If break, revert that change only. Compare GitHub history before inventing code. Complete file replacement preferred over blind patches.## ADMIN CONTROL ROOMS - BEATING HEART
Outside user app, separate admin link. Controls client availability and access to functionalities. No approval = no access delivery.

### CHAIRMAN CONTROL ROOM - ONLY CHAIRMAN
- Set tariff prices 50k/100k/200k/500k/1M and jobs per tariff. Validity unlimited.
- Set approved bank name/account number/account name displayed in app.
- Set Bronze/Silver/Gold/Diamond key prices and agent price.
- Verify tariff/key payment: sees transaction, uploaded receipt, agent/client details, approve/reject.
- On approval system credits dashboard with tariff jobs / delivers activation, iCODE/access, notification. History saved.
- Agent/GM/SubAdmin cannot edit tariff, jobs, bank details.

### APPLICATION REVIEW DUTY
Review Personal and Agent applications before approval: registered details, selfie photo, ID/documents, phone type. Approve/reject with reason, client notified. Agent order: Register -> Pending -> Admin approves -> Activation Code -> Tariff Shop -> Payment Made -> Chairman approves -> Jobs credited -> Agent Home opens.

### OPERATIONS
Dashboard stats users/agents/pending, users+agents list/status, transactions Flutterwave/Paystack/bank+receipts, announcements to bell, feedback view/reply, latest activity/history audit.
