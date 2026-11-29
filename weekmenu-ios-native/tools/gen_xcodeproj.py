"""Генерирует WeekMenu.xcodeproj по файлам в папке WeekMenu.

  python -I tools/gen_xcodeproj.py

Все .swift попадают в сборку, Resources/Assets.xcassets — каталог ресурсов,
Resources/Data и Resources/DishImages — папками целиком (folder reference).
Запускать после добавления или удаления swift-файлов.
"""
import hashlib
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'WeekMenu')
PROJ = os.path.join(ROOT, 'WeekMenu.xcodeproj')


def oid(*parts):
    return hashlib.md5('/'.join(parts).encode()).hexdigest()[:24].upper()


def q(s):
    return '"' + s.replace('\\', '\\\\').replace('"', '\\"') + '"' if any(c in s for c in ' -+$()@,;"<>') or not s else s


# дерево групп: путь папки → список (имя, тип)
swift = []
for d, ds, fs in os.walk(SRC):
    ds[:] = sorted(x for x in ds if x not in ('Data', 'DishImages', 'Assets.xcassets'))
    for f in sorted(fs):
        if f.endswith('.swift'):
            swift.append(os.path.relpath(os.path.join(d, f), SRC).replace(os.sep, '/'))
resources = [('Resources/Assets.xcassets', 'folder.assetcatalog'), ('Resources/Data', 'folder'), ('Resources/DishImages', 'folder')]

files = {}          # относительный путь → (fileRef id, build id, тип)
for p in swift:
    files[p] = (oid('ref', p), oid('build', p), 'sourcecode.swift')
for p, t in resources:
    files[p] = (oid('ref', p), oid('build', p), t)

groups = {'': []}   # путь группы → дочерние (путь)
for p in files:
    parts = p.split('/')
    for i in range(1, len(parts)):
        g = '/'.join(parts[:i])
        parent = '/'.join(parts[:i - 1])
        groups.setdefault(g, [])
        if g not in groups.setdefault(parent, []):
            groups[parent].append(g)
    groups.setdefault('/'.join(parts[:-1]), []).append(p)

PRODUCT = oid('product')
MAIN_GROUP, PRODUCTS_GROUP, ROOT_GROUP = oid('group', 'main'), oid('group', 'products'), oid('group', 'WeekMenu')
TARGET, PROJECT = oid('target'), oid('project')
SOURCES, RESOURCES, FRAMEWORKS = oid('phase', 'sources'), oid('phase', 'resources'), oid('phase', 'frameworks')
CL_PROJ, CL_TARGET = oid('cl', 'project'), oid('cl', 'target')
CFG = {k: oid('cfg', k) for k in ('pd', 'pr', 'td', 'tr')}

o = []
o.append('/* Begin PBXBuildFile section */')
for p, (ref, bid, t) in sorted(files.items()):
    phase = 'Sources' if t == 'sourcecode.swift' else 'Resources'
    o.append(f'\t\t{bid} /* {os.path.basename(p)} in {phase} */ = {{isa = PBXBuildFile; fileRef = {ref} /* {os.path.basename(p)} */; }};')
o.append('/* End PBXBuildFile section */\n')

o.append('/* Begin PBXFileReference section */')
for p, (ref, bid, t) in sorted(files.items()):
    n = os.path.basename(p)
    o.append(f'\t\t{ref} /* {n} */ = {{isa = PBXFileReference; lastKnownFileType = {t}; path = {q(n)}; sourceTree = "<group>"; }};')
o.append(f'\t\t{PRODUCT} /* WeekMenu.app */ = {{isa = PBXFileReference; explicitFileType = wrapper.application; includeInIndex = 0; path = WeekMenu.app; sourceTree = BUILT_PRODUCTS_DIR; }};')
o.append('/* End PBXFileReference section */\n')

o.append('/* Begin PBXFrameworksBuildPhase section */')
o.append(f'\t\t{FRAMEWORKS} /* Frameworks */ = {{\n\t\t\tisa = PBXFrameworksBuildPhase;\n\t\t\tbuildActionMask = 2147483647;\n\t\t\tfiles = (\n\t\t\t);\n\t\t\trunOnlyForDeploymentPostprocessing = 0;\n\t\t}};')
o.append('/* End PBXFrameworksBuildPhase section */\n')


def gid(g):
    return ROOT_GROUP if g == '' else oid('group', g)


def child_id(c):
    return files[c][0] if c in files else gid(c)


o.append('/* Begin PBXGroup section */')
o.append(f'\t\t{MAIN_GROUP} = {{\n\t\t\tisa = PBXGroup;\n\t\t\tchildren = (\n\t\t\t\t{ROOT_GROUP} /* WeekMenu */,\n\t\t\t\t{PRODUCTS_GROUP} /* Products */,\n\t\t\t);\n\t\t\tsourceTree = "<group>";\n\t\t}};')
o.append(f'\t\t{PRODUCTS_GROUP} /* Products */ = {{\n\t\t\tisa = PBXGroup;\n\t\t\tchildren = (\n\t\t\t\t{PRODUCT} /* WeekMenu.app */,\n\t\t\t);\n\t\t\tname = Products;\n\t\t\tsourceTree = "<group>";\n\t\t}};')
for g in sorted(groups):
    kids = sorted(groups[g], key=lambda c: (c in files, c.lower()))
    name = 'WeekMenu' if g == '' else os.path.basename(g)
    lines = ''.join(f'\t\t\t\t{child_id(c)} /* {os.path.basename(c)} */,\n' for c in kids)
    o.append(f'\t\t{gid(g)} /* {name} */ = {{\n\t\t\tisa = PBXGroup;\n\t\t\tchildren = (\n{lines}\t\t\t);\n\t\t\tpath = {q(name)};\n\t\t\tsourceTree = "<group>";\n\t\t}};')
o.append('/* End PBXGroup section */\n')

o.append('/* Begin PBXNativeTarget section */')
o.append(f'''\t\t{TARGET} /* WeekMenu */ = {{
\t\t\tisa = PBXNativeTarget;
\t\t\tbuildConfigurationList = {CL_TARGET};
\t\t\tbuildPhases = (
\t\t\t\t{SOURCES} /* Sources */,
\t\t\t\t{FRAMEWORKS} /* Frameworks */,
\t\t\t\t{RESOURCES} /* Resources */,
\t\t\t);
\t\t\tbuildRules = (
\t\t\t);
\t\t\tdependencies = (
\t\t\t);
\t\t\tname = WeekMenu;
\t\t\tproductName = WeekMenu;
\t\t\tproductReference = {PRODUCT} /* WeekMenu.app */;
\t\t\tproductType = "com.apple.product-type.application";
\t\t}};''')
o.append('/* End PBXNativeTarget section */\n')

o.append('/* Begin PBXProject section */')
o.append(f'''\t\t{PROJECT} /* Project object */ = {{
\t\t\tisa = PBXProject;
\t\t\tattributes = {{
\t\t\t\tBuildIndependentTargetsInParallel = 1;
\t\t\t\tLastSwiftUpdateCheck = 1500;
\t\t\t\tLastUpgradeCheck = 1500;
\t\t\t\tTargetAttributes = {{
\t\t\t\t\t{TARGET} = {{
\t\t\t\t\t\tCreatedOnToolsVersion = 15.0;
\t\t\t\t\t}};
\t\t\t\t}};
\t\t\t}};
\t\t\tbuildConfigurationList = {CL_PROJ};
\t\t\tcompatibilityVersion = "Xcode 14.0";
\t\t\tdevelopmentRegion = ru;
\t\t\thasScannedForEncodings = 0;
\t\t\tknownRegions = (
\t\t\t\tru,
\t\t\t\ten,
\t\t\t\tde,
\t\t\t\tBase,
\t\t\t);
\t\t\tmainGroup = {MAIN_GROUP};
\t\t\tproductRefGroup = {PRODUCTS_GROUP} /* Products */;
\t\t\tprojectDirPath = "";
\t\t\tprojectRoot = "";
\t\t\ttargets = (
\t\t\t\t{TARGET} /* WeekMenu */,
\t\t\t);
\t\t}};''')
o.append('/* End PBXProject section */\n')


def phase(pid, isa, name, kind):
    lines = ''.join(f'\t\t\t\t{bid} /* {os.path.basename(p)} in {name} */,\n'
                    for p, (ref, bid, t) in sorted(files.items()) if (t == 'sourcecode.swift') == (kind == 'src'))
    return f'\t\t{pid} /* {name} */ = {{\n\t\t\tisa = {isa};\n\t\t\tbuildActionMask = 2147483647;\n\t\t\tfiles = (\n{lines}\t\t\t);\n\t\t\trunOnlyForDeploymentPostprocessing = 0;\n\t\t}};'


o.append('/* Begin PBXResourcesBuildPhase section */')
o.append(phase(RESOURCES, 'PBXResourcesBuildPhase', 'Resources', 'res'))
o.append('/* End PBXResourcesBuildPhase section */\n')
o.append('/* Begin PBXSourcesBuildPhase section */')
o.append(phase(SOURCES, 'PBXSourcesBuildPhase', 'Sources', 'src'))
o.append('/* End PBXSourcesBuildPhase section */\n')

COMMON = {
    'ALWAYS_SEARCH_USER_PATHS': 'NO', 'CLANG_ENABLE_MODULES': 'YES', 'CLANG_ENABLE_OBJC_ARC': 'YES', 'COPY_PHASE_STRIP': 'NO',
    'ENABLE_STRICT_OBJC_MSGSEND': 'YES', 'ENABLE_USER_SCRIPT_SANDBOXING': 'YES', 'GCC_C_LANGUAGE_STANDARD': 'gnu17',
    'IPHONEOS_DEPLOYMENT_TARGET': '16.0', 'SDKROOT': 'iphoneos',
}
PDEBUG = dict(COMMON, DEBUG_INFORMATION_FORMAT='dwarf', ENABLE_TESTABILITY='YES', GCC_OPTIMIZATION_LEVEL='0', ONLY_ACTIVE_ARCH='YES',
              SWIFT_ACTIVE_COMPILATION_CONDITIONS='"DEBUG $(inherited)"', SWIFT_OPTIMIZATION_LEVEL='"-Onone"')
PRELEASE = dict(COMMON, DEBUG_INFORMATION_FORMAT='"dwarf-with-dsym"', ENABLE_NS_ASSERTIONS='NO', SWIFT_COMPILATION_MODE='wholemodule',
                SWIFT_OPTIMIZATION_LEVEL='"-O"', VALIDATE_PRODUCT='YES')
TARGET_S = {
    'ASSETCATALOG_COMPILER_APPICON_NAME': 'AppIcon', 'CODE_SIGN_STYLE': 'Automatic', 'CURRENT_PROJECT_VERSION': '1',
    'DEVELOPMENT_TEAM': '""', 'GENERATE_INFOPLIST_FILE': 'YES',
    'INFOPLIST_KEY_CFBundleDisplayName': '"Меню на неделю"', 'INFOPLIST_KEY_ITSAppUsesNonExemptEncryption': 'NO',
    'INFOPLIST_KEY_LSApplicationCategoryType': '"public.app-category.food-and-drink"',
    'INFOPLIST_KEY_UIApplicationSceneManifest_Generation': 'YES', 'INFOPLIST_KEY_UIApplicationSupportsIndirectInputEvents': 'YES',
    'INFOPLIST_KEY_UILaunchScreen_Generation': 'YES', 'INFOPLIST_KEY_UIStatusBarStyle': 'UIStatusBarStyleDarkContent',
    'INFOPLIST_KEY_UISupportedInterfaceOrientations_iPhone': 'UIInterfaceOrientationPortrait',
    'INFOPLIST_KEY_UIUserInterfaceStyle': 'Light',
    'LD_RUNPATH_SEARCH_PATHS': '(\n\t\t\t\t\t"$(inherited)",\n\t\t\t\t\t"@executable_path/Frameworks",\n\t\t\t\t)',
    'MARKETING_VERSION': '1.0', 'PRODUCT_BUNDLE_IDENTIFIER': 'ru.weekmenu.app', 'PRODUCT_NAME': '"$(TARGET_NAME)"',
    'SWIFT_EMIT_LOC_STRINGS': 'NO', 'SWIFT_VERSION': '5.0', 'TARGETED_DEVICE_FAMILY': '1',
}


def cfg(cid, name, settings):
    body = ''.join(f'\t\t\t\t{k} = {v};\n' for k, v in sorted(settings.items()))
    return f'\t\t{cid} /* {name} */ = {{\n\t\t\tisa = XCBuildConfiguration;\n\t\t\tbuildSettings = {{\n{body}\t\t\t}};\n\t\t\tname = {name};\n\t\t}};'


o.append('/* Begin XCBuildConfiguration section */')
o += [cfg(CFG['pd'], 'Debug', PDEBUG), cfg(CFG['pr'], 'Release', PRELEASE), cfg(CFG['td'], 'Debug', TARGET_S), cfg(CFG['tr'], 'Release', TARGET_S)]
o.append('/* End XCBuildConfiguration section */\n')


def clist(cid, a, b):
    return (f'\t\t{cid} = {{\n\t\t\tisa = XCConfigurationList;\n\t\t\tbuildConfigurations = (\n\t\t\t\t{a} /* Debug */,\n\t\t\t\t{b} /* Release */,\n'
            f'\t\t\t);\n\t\t\tdefaultConfigurationIsVisible = 0;\n\t\t\tdefaultConfigurationName = Release;\n\t\t}};')


o.append('/* Begin XCConfigurationList section */')
o += [clist(CL_PROJ, CFG['pd'], CFG['pr']), clist(CL_TARGET, CFG['td'], CFG['tr'])]
o.append('/* End XCConfigurationList section */')

text = '// !$*UTF8*$!\n{\n\tarchiveVersion = 1;\n\tclasses = {\n\t};\n\tobjectVersion = 56;\n\tobjects = {\n\n' + '\n'.join(o) + \
       f'\n\t}};\n\trootObject = {PROJECT} /* Project object */;\n}}\n'

os.makedirs(os.path.join(PROJ, 'project.xcworkspace'), exist_ok=True)
os.makedirs(os.path.join(PROJ, 'xcshareddata', 'xcschemes'), exist_ok=True)
open(os.path.join(PROJ, 'project.pbxproj'), 'w', encoding='utf-8', newline='\n').write(text)
open(os.path.join(PROJ, 'project.xcworkspace', 'contents.xcworkspacedata'), 'w', encoding='utf-8', newline='\n').write(
    '<?xml version="1.0" encoding="UTF-8"?>\n<Workspace\n   version = "1.0">\n   <FileRef\n      location = "self:">\n   </FileRef>\n</Workspace>\n')
ref = f'''<BuildableReference
               BuildableIdentifier = "primary"
               BlueprintIdentifier = "{TARGET}"
               BuildableName = "WeekMenu.app"
               BlueprintName = "WeekMenu"
               ReferencedContainer = "container:WeekMenu.xcodeproj">
            </BuildableReference>'''
open(os.path.join(PROJ, 'xcshareddata', 'xcschemes', 'WeekMenu.xcscheme'), 'w', encoding='utf-8', newline='\n').write(f'''<?xml version="1.0" encoding="UTF-8"?>
<Scheme LastUpgradeVersion = "1500" version = "1.7">
   <BuildAction parallelizeBuildables = "YES" buildImplicitDependencies = "YES">
      <BuildActionEntries>
         <BuildActionEntry buildForTesting = "YES" buildForRunning = "YES" buildForProfiling = "YES" buildForArchiving = "YES" buildForAnalyzing = "YES">
            {ref}
         </BuildActionEntry>
      </BuildActionEntries>
   </BuildAction>
   <TestAction buildConfiguration = "Debug" selectedDebuggerIdentifier = "Xcode.DebuggerFoundation.Debugger.LLDB" selectedLauncherIdentifier = "Xcode.DebuggerFoundation.Launcher.LLDB" shouldUseLaunchSchemeArgsEnv = "YES">
   </TestAction>
   <LaunchAction buildConfiguration = "Debug" selectedDebuggerIdentifier = "Xcode.DebuggerFoundation.Debugger.LLDB" selectedLauncherIdentifier = "Xcode.DebuggerFoundation.Launcher.LLDB" launchStyle = "0" useCustomWorkingDirectory = "NO" ignoresPersistentStateOnLaunch = "NO" debugDocumentVersioning = "YES" debugServiceExtension = "internal" allowLocationSimulation = "YES">
      <BuildableProductRunnable runnableDebuggingMode = "0">
         {ref}
      </BuildableProductRunnable>
   </LaunchAction>
   <ProfileAction buildConfiguration = "Release" shouldUseLaunchSchemeArgsEnv = "YES" savedToolIdentifier = "" useCustomWorkingDirectory = "NO" debugDocumentVersioning = "YES">
   </ProfileAction>
   <AnalyzeAction buildConfiguration = "Debug">
   </AnalyzeAction>
   <ArchiveAction buildConfiguration = "Release" revealArchiveInOrganizer = "YES">
   </ArchiveAction>
</Scheme>
''')
print('файлов swift:', len(swift), '| групп:', len(groups))
