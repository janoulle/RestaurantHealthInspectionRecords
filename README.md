# RestaurantHealthInspectionRecords
Update to my first android app which displays latest inspection results for counties in NorthEast GA


This is very much a work in progress. I am hoping to use this as a opportunity to re-learn Android and best practices. Some significant changes from the first version of the app include:

1. Using a realtime database (Firebase) instead of an SQLite database. This is a Google product that has some nice support for Android baked in already! This solves an earlier problem I had where I needed a way to ensure regular updates to the application database. Now, an update to the data doesn't require an app update.
2. Learning best practices for managing actions that could take a while to resolve e.g. geocoding an address. Previously, I was doing a lot of heavy lifting on the UI thread and in this incarnation of the app, I'll be making use of IntentServices.
3. Switch to gradle based way of development using Android Studio (previous version of the app was built using Eclipse)
4. Incorporate best practices on release management of the application. 
5. Incorporate best practices on capturing metrics related to exceptional events within the app. Firebase and Fabric are both Google products that I'm leveraging for this.
6. Incorporate best practices on managing keys and secrets. Previously, I was hardcoding the aforementioned items directly within the Java code and this time, taking advantage of gradle and learning to love my .gitignore file. Eventually, I'd like to learn more about using Proguard.
7. There are no tests currently. Try not to judge me too harshly. 


## Transport security maintenance

The current security patch removes HTTP body/header logging, network inspection and automatic Stetho initialization. Push-token/message content is no longer printed. Firebase messaging services are private components. Provider URLs must use HTTPS, and cleartext traffic is disabled in the manifest.

Retrofit 3.0.0, OkHttp 4.12.0, Commons Text 1.15.0 and JUnit 4.13.2 replace the vulnerable direct versions. Retrofit documents forward compatibility with 2.x consumers. OkHttp requires Android 5.0 (API 21), so the declared minimum rises from 16 to 21. No installed application, provider, signing key or deployment is changed.

The independent `tooling/http-validation` build compiles the actual transport and binary-encoding source with Java 8 compatibility using JDK 17.0.21.1+2 and Gradle 9.9.4. Synthetic constants and empty provider interfaces isolate private configuration; they do not verify provider endpoints, query formats or authentication. Its tests exercise actual TLS rejection, hostname validation, JSON conversion, content-free transport and existing binary conversions using loopback fixtures. App execution and scans occur only on disposable hosted runners, with network disabled during tests and no real credentials.

The full legacy Android build, retired Firebase/Fabric/Yelp clients and client-side AWS credential design, release signing and embedded-secret configuration remain migration work. The small transport test build is not an APK build or a whole-application audit. Do not distribute this application from that result alone. Private provider access must move behind an authenticated backend before API-secret fields are restored or used. No credential file was inspected, used or changed.

[Retrofit compatibility](https://github.com/lysine-dev/retrofit/releases/tag/3.0.0) supports the selected compatible transport line. Restore and run the scoped check on a disposable machine with the module's `.java-version` and `gradle -p tooling/http-validation test`; use its reviewed lock. The original Android wrapper is not used by that check and remains part of the broader build migration.

The TLS fixtures pin test DNS and the listener to the same IPv4 loopback address. Otherwise a rejected handshake could be followed by an unrelated IPv6 connection refusal and hide the certificate-specific result. Trust and hostname checks remain the production defaults; only the synthetic listener address is controlled.

The hosted JDK trust store is mounted read-only into the test container. Its original path can be a symlink to a host system file absent from the test image; that produced an empty trust-root error, not the expected rejection of a self-signed fixture. A separate test now requires the existing default trust roots before the TLS cases can pass. No certificate verification is disabled or weakened.

The reviewed transport graph contains 18 resolved records. All nine scoped tests passed and its offline advisory scan had zero matches. The committed lock is now strict; routine CI neither regenerates it nor substitutes provider fixtures for a full Android build. The exact reviewed merge passed its hosted checks; later changes still require their own exact-head validation.

Source-reference review found that the AWS Android SDK was used only to return the fixed `us-east-1` region string; the old Cognito initialization is commented out. The equivalent string removes those unused SDKs. Unused AutoValue processors and Guice are removed too. The build task that printed a Maps key is removed. Existing client-side AWS signing and embedded-secret architecture still need a separate migration; no signing algorithm or credential is changed here.

## Transport version alignment

The old Android `resolutionStrategy.force` still selected OkHttp 3.7.0 even
after the dependency declaration requested 4.12.0. That override is removed.
The Android build and isolated test module now load the same small version
script for Retrofit, OkHttp and Commons Text. A future version update must
change this single owner and refresh the strict test lock through review.

The existing nine hosted tests and 18-record audit validate this scoped
transport contract. They still do not resolve the complete legacy Android
graph or build an APK. The remaining Android/Firebase/Fabric migration and
provider/backend boundaries above remain open. No private Gradle properties,
keystore, provider account or owner-Mac project execution is used.
