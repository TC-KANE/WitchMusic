"""Apply the WitchWave variant to a clean pinned Mochy Music checkout."""
from pathlib import Path
import re, shutil
root = Path('upstream')
app = root/'app'
src = app/'src'
gradle = app/'build.gradle.kts'
data = gradle.read_text().replace('applicationId = "com.mochyy.mochymusic"', 'applicationId = "com.covenantdevs.witchwave.nativeplayer"')
data = re.sub(r'versionName = "[^"]+"','versionName = "0.7.0"',data)
data = data.replace('isMinifyEnabled = true','isMinifyEnabled = false').replace('isShrinkResources = true','isShrinkResources = false')
gradle.write_text(data)
shutil.copyfile('android/res/drawable/icon.xml',src/'main/res/drawable/witchwave.xml')
for f in src.rglob('*.xml'):
    s = f.read_text()
    t = re.sub(r'(<string\b[^>]*name="app_name"[^>]*>).*?</string>', r'\g<1>WitchWave</string>', s)
    if f.name == 'AndroidManifest.xml':
        t = t.replace('@mipmap/ic_launcher_round','@drawable/witchwave').replace('@mipmap/ic_launcher"','@drawable/witchwave"')
    if s != t:
        print(f)
        f.write_text(t)
for f in src.rglob('*.kt'):
    s = f.read_text()
    t = re.sub(r'(HideUpdateNoticeKey,\s*(?:defaultValue = )?)false',r'\g<1>true',s)
    t = re.sub(r'(DynamicThemeKey,\s*(?:defaultValue = )?)true',r'\g<1>false',t)
    t = re.sub(r'(val DefaultThemeColor = Color\()0x[0-9a-fA-F]+',r'\g<1>0xFFC22B49',t)
    if s != t: 
        print(f)
        f.write_text(t)
shutil.copyfile('native/NOTICE.md',root/'WITCHWAVE.md')

# WitchWave 0.7.0, native Compose UI. Keep database, package, service and account providers.
from base64 import b64decode
from zlib import decompress
base = src/'main/kotlin/com/mochyy/mochymusic'
def patch(file,old,new):
    data=file.read_text()
    if data.count(old)!=1:
        raise ValueError(f'Unexpected source structure in {file}: {old[:48]}')
    file.write_text(data.replace(old,new))

patch(gradle, 'versionCode = 74', 'versionCode = 75')
shutil.copyfile('native/WitchWave.kt',base/'WitchWave.kt')
for n in (500,700):
    (src/f'main/res/font/wave{n}.ttf').write_bytes(decompress(b64decode(Path(f'native/fonts/wave{n}.txt').read_text())))
(src/'main/assets').mkdir(exist_ok=True)
shutil.copyfile('native/fonts/OFL.txt',src/'main/assets/Montserrat-OFL.txt')
patch(base/'ui/screens/NavigationBuilder.kt','HomeScreen(navController = navController, snackbarHostState = snackbarHostState)','com.mochyy.mochymusic.WitchWave(navController)')
main=base/'MainActivity.kt'
patch(main,'introRequested = savedInstanceState == null && intent?.action == Intent.ACTION_MAIN','introRequested = false')
patch(main,'visible = shouldShowTopBar,','visible = shouldShowTopBar && currentRoute != Screens.Home.route,')
patch(main,'bottomBar = {\n                                val onNavItemClick','bottomBar = {\n                                if (currentRoute != Screens.Home.route) {\n                                val onNavItemClick')
patch(main,'                            },\n                            modifier = Modifier\n                                .fillMaxSize()\n                                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)','                                }\n                            },\n                            modifier = Modifier\n                                .fillMaxSize()\n                                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)')
patch(main,'if (getAutoUpdateCheckSetting(context)) {','if (false) { // Release updates are managed by WitchWave')
patch(main,'HomeUpdatePrompt(currentRoute = currentRoute)','// WitchWave updates are on GitHub.')
patch(main,'enabled = setupCompleted && onboardedHere && !forceShowSetup && !finishingSetup,','enabled = false,')
wizard=base/'ui/screens/setup/SetupWizardScreen.kt'
patch(wizard,'Step.Welcome -> WelcomeStep(isHiding = isLeavingWelcome, onNext = ::leaveWelcome)','Step.Welcome -> com.mochyy.mochymusic.WaveWelcome(::leaveWelcome)')
patch(wizard,'Step.BeforeThat -> BeforeThatPage(','Step.BeforeThat -> com.mochyy.mochymusic.WaveWelcome(')
patch(wizard,'onNew = { go(Step.ImportAsk) },','onNew = { vm.saveCard(); vm.closeProvider(); onComplete("", null) },')
patch(next(base.rglob('TermsPage.kt')),'PoppingMascot(R.drawable.mochy_reading, entrance)','com.mochyy.mochymusic.WaveBrand()')
