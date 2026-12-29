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
$publishedPack=Join-Path $PSScriptRoot '../../resourcepack/Infuse-1.2.zip'
if(!(Test-Path $publishedPack)){$publishedPack='../Infuse-Pack.zip'}
$hash=(Get-FileHash $publishedPack -Algorithm SHA1).Hash.ToLowerInvariant()
if($hash -ne '68155ce836b5b7a0ba775719505938a7897b8bfa'){throw 'Infuse-Pack 1.2 stimmt nicht mit dem Release überein'}
$url='https://raw.githubusercontent.com/MaxZwo/TPoD-SMP-Core/v1.0.51/resourcepack/Infuse-1.2.zip'
[IO.File]::WriteAllText("$PWD/build/Pack.java","package integration; final class Pack {static final String URL=`"$url`", SHA1=`"$hash`";}")
@('-cp',('"'+$cp.Replace('\','/')+'"'),'-proc:none','--release','21','-d','build/plugin','src/Scope.java','src/NpcLabel.java','src/RecipeBook.java','src/Stones.java','build/Pack.java') | Set-Content -Encoding ascii build/pluginargs
& "$jdk/javac" '@build/pluginargs'
if($LASTEXITCODE){throw 'Integration'}
$yml=(Get-Content build/plugin/plugin.yml -Raw).Replace("version: '1.3.2'","version: '1.3.2-tpod.7'").Replace('name: Infuse','name: TPoD-Infuse').Replace('  infuse:',"  infuse:`n  steinfreigabe:`n    permission: infuse.admin`n  infuseadmin:").Replace("  recipes:","  recipes:`n    description: Infuse-Rezeptbuch`n  recipe:`n    description: Infuse-Rezeptbuch").Replace('  controls:','').Replace('authors:',"depend: [TPoD-SMP-Core]`nauthors:")
[IO.File]::WriteAllText((Resolve-Path build/plugin/plugin.yml),$yml)
Add-Content build/plugin/config.yml "`ntpod-pack-url: ''`ntpod-pack-sha1: '$hash'"
& "$jdk/jar" cf ../TPoD-Infuse.jar -C build/plugin .
if($LASTEXITCODE){throw 'JAR'}










