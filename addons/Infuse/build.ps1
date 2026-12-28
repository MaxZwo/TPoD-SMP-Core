$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$jdk='C:/Program Files/Java/jdk-26/bin'
$original="$env:USERPROFILE/Downloads/InfuseS1Revamp-1.3.2.jar"
$repo="$env:USERPROFILE/.m2/repository"
$api=Get-Item "$repo/io/papermc/paper/paper-api/1.21.11-R0.1-SNAPSHOT/paper-api-1.21.11-R0.1-SNAPSHOT.jar"
$asm=Get-Item "$repo/org/ow2/asm/asm/9.7/asm-9.7.jar","$repo/org/ow2/asm/asm-tree/9.7/asm-tree-9.7.jar"
$libs=Get-ChildItem $repo -Recurse -Filter '*.jar' | Where-Object Name -NotMatch 'sources|javadoc|paper-api|^asm'
$cp=(@($original,$api.FullName,"$repo/net/kyori/adventure-api/4.26.1/adventure-api-4.26.1.jar")+$asm.FullName+$libs.FullName) -join ';'
New-Item -ItemType Directory -Force build/tool,build/plugin | Out-Null
@('-cp',('"'+$cp.Replace('\','/')+'"'),'-proc:none','--release','21','-d','build/tool','src/Adapt.java') | Set-Content -Encoding ascii build/compile
& "$jdk/javac" '@build/compile'
if($LASTEXITCODE){throw 'Build tool'}
@('-cp',('"build/tool;'+$cp.Replace('\','/')+'"'),'Adapt',('"'+$original.Replace('\','/')+'"'),'build/plugin') | Set-Content -Encoding ascii build/adapt
& "$jdk/java" '@build/adapt'
if($LASTEXITCODE){throw 'Transformation'}
Copy-Item -LiteralPath "$env:USERPROFILE/Downloads/InfusePack (1).zip" -Destination ../Infuse-Pack.zip -Force
[IO.File]::WriteAllText("$PWD/build/pack.mcmeta",'{"pack":{"min_format":[97,1],"max_format":[104,0],"description":"TPoD Infuse | Duckiee2"}}')
$assets='build/pack-assets/assets/infuse'
New-Item -ItemType Directory -Force "$assets/items","$assets/models/item","$assets/textures/item" | Out-Null
foreach($effect in 'ender','feather','frost','haste','heart','invis','regen','strength','thunder','emerald','fire','ocean','speed'){
    $sourceZip=[IO.Compression.ZipFile]::OpenRead((Resolve-Path ../Infuse-Pack.zip))
    try {
        $texture=$sourceZip.GetEntry("assets/infuse/textures/custom/$effect.png")
        [IO.Compression.ZipFileExtensions]::ExtractToFile($texture,"$PWD/$assets/textures/item/$effect.png",$true)
    } finally { $sourceZip.Dispose() }
    [IO.File]::WriteAllText("$PWD/$assets/items/$effect.json",('{"model":{"type":"minecraft:model","model":"infuse:item/'+$effect+'"}}'))
    [IO.File]::WriteAllText("$PWD/$assets/models/item/$effect.json",('{"parent":"minecraft:item/generated","textures":{"layer0":"infuse:item/'+$effect+'"}}'))
}
Expand-Archive -LiteralPath recipe-icons.zip -DestinationPath "$assets/textures/gui/sprites/recipe" -Force
& "$jdk/jar" uf ../Infuse-Pack.zip -C build pack.mcmeta -C build/pack-assets assets
if($LASTEXITCODE){throw 'Pack'}
$hash=(Get-FileHash ../Infuse-Pack.zip -Algorithm SHA1).Hash.ToLowerInvariant()
$url='https://raw.githubusercontent.com/MaxZwo/TPoD-SMP-Core/v1.0.51/resourcepack/Infuse-1.2.zip'
[IO.File]::WriteAllText("$PWD/build/Pack.java","package integration; final class Pack {static final String URL=`"$url`", SHA1=`"$hash`";}")
@('-cp',('"'+$cp.Replace('\','/')+'"'),'-proc:none','--release','21','-d','build/plugin','src/Scope.java','src/NpcLabel.java','src/RecipeBook.java','build/Pack.java') | Set-Content -Encoding ascii build/pluginargs
& "$jdk/javac" '@build/pluginargs'
if($LASTEXITCODE){throw 'Integration'}
$yml=(Get-Content build/plugin/plugin.yml -Raw).Replace("version: '1.3.2'","version: '1.3.2-tpod.3'").Replace('name: Infuse','name: TPoD-Infuse').Replace('  infuse:',"  infuse:`n  infuseadmin:").Replace("  recipes:","  recipes:`n    description: Infuse-Rezeptbuch`n  recipe:`n    description: Infuse-Rezeptbuch").Replace('  controls:','').Replace('authors:',"depend: [TPoD-SMP-Core]`nauthors:")
[IO.File]::WriteAllText((Resolve-Path build/plugin/plugin.yml),$yml)
Add-Content build/plugin/config.yml "`ntpod-pack-url: ''`ntpod-pack-sha1: '$hash'"
& "$jdk/jar" cf ../TPoD-Infuse.jar -C build/plugin .
if($LASTEXITCODE){throw 'JAR'}






