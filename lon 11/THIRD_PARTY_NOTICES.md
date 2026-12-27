# Lon 11 credits

Local 1.2.0 adapts the Autism Client Scaffold engine and its supporting settings, rotation, input and placement classes from the existing Lon 26.2 source. The supplied Autism-Client-main (2) source was used for comparison. See LICENSE_autism for the upstream GPL terms. Lon 11 supplies the binding adapter, integration with its hand controls, client hooks, block filter presets and HUD. No third-party client executable or archive build script was imported for this work.

The additional Building and Utility modules use Lon code with behavior references from the supplied Autism, Meteor, Echo and Corz sources. These include bed shells, connected mining, fishing, climbing, light overlays, jump and break delay, and local sky controls. The anubis78 archive contains resource-pack assets and was not bundled. This combined build is for local use.

Local 1.1.3 embeds the unmodified Fabric releases of [OpSec by aurickk](https://github.com/aurickk/OpSec/releases/tag/V1.1.7.1) and [ViaFabricPlus by ViaVersion](https://github.com/ViaVersion/ViaFabricPlus/releases/tag/4.4.15). Their respective licenses apply to the nested archives.

Local 1.1.2 adapts Anubis Client 1.0 by 4ldenz (GPL v3, see LICENSE_anubis) for the anchor and crystal sequences, guard logic and block overlay. The backup contained failed decompilations for the macros, so those methods were recovered by static inspection of the supplied 1.21.11 archive and mapped to Lon input, settings and rendering. No Anubis binary is bundled. Keep this combined build local due to the Corz restrictions below.

This local 1.1.1 build contains adapted portions of the user-supplied CorzClient 2.0.1 sources and PNG assets. Corz declares All Rights Reserved. The Lon MIT license does not cover those portions. See the included Lucide notice under assets/lon/corz/lucide-LICENSE.txt for the icon artwork it covers.

The 1.21.11 port uses the original Lon module conventions, motion curves, input defaults, HUD concepts and first-person adjustments. The original client declares the MIT license. The PvP actions and renderer here have been implemented for the 1.21.11 APIs. The local Autism Client, Meteor Client and Anubis sources were used as references. None of their complete clients or optional native UI libraries are bundled.

The two Geist fonts came from the supplied font backup. They are distributed under the SIL Open Font License 1.1. The copyright and license travel with the files in [assets/lon/fonts/OFL.txt](src/main/resources/assets/lon/fonts/OFL.txt).

The optional Modrinth pack includes an unmodified [Fabric API](https://github.com/FabricMC/fabric) 0.141.3+1.21.11 JAR. Its Apache 2.0 license is included in that JAR as LICENSE-fabric-api. The standalone Lon mod requires Fabric API to be installed separately.

The project includes the Gradle wrapper from the original build. Gradle is distributed under the Apache License 2.0. Minecraft and Fabric Loader are supplied by the player's launcher.
