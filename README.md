# To Do List Task Planner (version 0.7.2)

Native Android app (Kotlin + Jetpack Compose). Built in the cloud by GitHub Actions.
Package name: com.samuel.taskplanner   Version file: version.properties

## One-time setup

1. Create the signing key (once, on your PC):
       pip install cryptography
       python make_keystore.py
   It creates task-planner-release.p12 and two github_secret_*.txt files.
   BACK THESE THREE FILES UP somewhere safe. Never put them in the repository.

2. On GitHub, create a new repository (private is fine).
   Settings -> Secrets and variables -> Actions -> New repository secret:
       Name: KEYSTORE_BASE64     Value: the content of github_secret_KEYSTORE_BASE64.txt
       Name: KEYSTORE_PASSWORD   Value: the content of github_secret_KEYSTORE_PASSWORD.txt

## Build

3. Put the project files in the repository (git is easiest):
       git init -b main
       git add .
       git commit -m "version 0.7.0"
       git remote add origin <your repository address>
       git push -u origin main
   (.gitignore already keeps the key files out.)

4. Open the Actions tab. The "Build APK" run takes about 5-10 minutes the first time.
   When it is green, open the run. At the bottom, under Artifacts, download
   To-Do-List-Task-Planner-v0.7.0.apk and install it on your phone.

## Next stages

Unzip the new project over the same folder, then:
       git add .
       git commit -m "version 0.7.0"
       git push
The new APK installs over the old one and keeps your tasks, as long as the same
signing key (the two secrets) and package name are used.

## If the build fails

Open the failed run, open the failed step, copy the red error text and send it to Claude.

## Tests

Unit tests are in app/src/test. GitHub runs them in a separate job called "unit-tests" on every push
(they do not block the APK build). They cover repeating tasks, the Me statistics, reminder times,
the default date for new tasks, the voice language choice and the built-in sounds.

## What is new in 0.7.0

Clear all done tasks (Done tab), widget card fits its tasks, reminders card removed from Settings,
see-through header over wallpapers, readable text over any background, 16 built-in wallpapers and
16 colour themes (pick a wallpaper and apply its matching colours), percentages on the chart,
confetti and encouraging words when a task is done (can be switched off in Settings).

0.7.1 adds 12 more wallpapers (28 in total) in the most popular styles (AMOLED black, soft gradients,
floating islands, underwater, crystals, Y2K, glass, planet, jungle, retro grid, zen) and 9 more themes (25 in total).

## Publishing to the stores (0.7.2)

Every build on GitHub now makes two files: the `.apk` (Samsung, Xiaomi, Vivo, OPPO, Huawei and other stores) and the `.aab` (Google Play).
The app targets Android 16 (API 36), the level Google Play requires from 31 August 2026.

1. Put your real email address in `docs/privacy-policy.html` (replace `YOUR-EMAIL@example.com`).
2. Publish the policy as a link: on GitHub open Settings > Pages, choose "Deploy from a branch", branch `main`, folder `/docs`.
   The link will be `https://YOUR-USER.github.io/YOUR-REPO/privacy-policy.html`.
3. Open `store/STORE_LISTING.md` for descriptions, form answers and permission explanations. The icon and banner are in `store/`.
4. Keep the same signing key for ever. Back up the `.p12` file and password: losing them means you cannot update the app.
