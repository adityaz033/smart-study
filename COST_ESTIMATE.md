# Cost Estimate — Smart Study

## Target Architecture: ₹0 Upfront (Firebase Spark Free Tier)

### Free Spark Tier Quotas & Expected Usage Profile
| Resource | Firebase Spark Free Quota | App Design & Mitigation | Estimated Cost |
|---|---|---|---|
| **Authentication (Google Sign-In)** | Unlimited free MAU | Credential Manager Google Sign-In + Firestore profile/username mapping | **₹0** |
| **Cloud Firestore Storage** | 1 GiB stored | Photos compressed <= 200 KB, inline voice/docs <= 280 KB | **₹0** |
| **Firestore Document Reads** | 50,000 / day | Room caches Study tools offline; chat rooms paginate via `"Load older messages"` (`limitCount`) | **₹0** |
| **Firestore Document Writes** | 20,000 / day | Offline write queue batches Study edits when connected | **₹0** |
| **Firestore Network Egress** | 10 GiB / month | Compressed avatars, stories, and inline attachments | **₹0** |
| **WebRTC 1:1 Voice Signaling** | Uses Firestore reads/writes + free Google STUN (`stun.l.google.com:19302`) | ~15–25 doc writes per call; media flows P2P over DTLS/SRTP | **₹0** |
| **Offline PDF Viewer** | On-device SAF + `PdfRenderer` | Zero cloud storage or bandwidth used | **₹0** |

## Optional Upgrades (Only If Needed Later)
- **TURN Relay Server:** If peers are behind strict symmetric carrier NATs where STUN P2P fails, configure a free-tier metered TURN quota or self-host Coturn on a low-cost VPS (~₹300–₹450/mo) and paste the URI into **Admin Panel -> Config**.
- **Firebase Cloud Functions / Blaze Plan:** Needed only if upgrading from in-app notification listeners to automated server-side background FCM push triggers, SMS/WhatsApp OTP webhooks, or Firebase Storage for files larger than 280 KB.
