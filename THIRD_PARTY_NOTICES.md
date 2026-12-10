# Third-party mods and source integrations

Triple T Client includes third-party projects whose authors retain ownership. Source-integrated projects are identified below; packaged JARs remain unmodified.

| Project | Version / Minecraft | Integration | Project | License |
| --- | --- | --- | --- | --- |
| Sodium | 0.9.2 / 26.2 | Unmodified JAR | https://github.com/CaffeineMC/sodium | PolyForm Shield 1.0.0; see `LICENSE.md` inside its JAR |
| Sodium Extra | 0.9.4 / 26.2 | Unmodified JAR | https://github.com/FlashyReese/sodium-extra | LGPL-3.0; see `LICENSE.txt` inside its JAR |
| Reese's Sodium Options | 2.2.4 / 26.2 | Unmodified JAR | https://github.com/FlashyReese/reeses-sodium-options | MIT; see `LICENSE.txt` inside its JAR |
| Shulker Box Tooltip | 5.4.1 / 26.2 | Unmodified JAR | https://github.com/MisterPeModder/ShulkerBoxTooltip | MIT; see `licenses/SHULKER_BOX_TOOLTIP_LICENSE.txt` |
| Mouse Tweaks | 2.31 / 26.2 Fabric | Unmodified JAR | https://github.com/YaLTeR/MouseTweaks | BSD-3-Clause; see `licenses/MOUSE_TWEAKS_LICENSE.txt` |
| OpSec | 1.1.7.1 / 26.2 | Java source integrated under `src/main/java/aurick/opsec` | https://github.com/aurickk/OpSec | GPL-3.0-only; see `licenses/OPSEC_LICENSE.txt` |
| Meteor Client Freecam | Source port | Freecam behavior adapted into `FreecamModule` | https://github.com/MeteorDevelopment/meteor-client | GPL-3.0; see `licenses/METEOR_CLIENT_LICENSE.txt` |

OpSec is integrated as source so its client initializer and mixins load through Triple T. Its separate JAR is not packaged. The OpSec disclaimer remains in the startup notice. Mouse Tweaks is still included as its upstream JAR and is preconfigured with RMB tweak, both LMB tweaks, and wheel tweak enabled; its settings are in `config/MouseTweaks.cfg`.

The integrated Free Look module adapts the hold/toggle, perspective, and camera-yaw-limit behavior from [Celibistrial's Freelook project](https://github.com/Celibistrial/freelook), version 1.4.4. It is integrated into Triple T rather than shipped as a separate mod. The upstream license is included as `licenses/FREELOOK_LICENSE.txt`.

The integrated Kill Aura module adapts target filtering, priority modes, critical-hit timing and weapon selection from the KillAura module of AUTISM Client (GPL-3.0). It runs only in private singleplayer worlds. The upstream license is included as `licenses/AUTISM_CLIENT_LICENSE.txt`.

The integrated Freecam module adapts the Freecam movement and camera behavior from Meteor Client. The Baritone click-to-path option is omitted because Baritone is not included in this client. The upstream license is included as `licenses/METEOR_CLIENT_LICENSE.txt`.

To install, extract the pack and copy all six JAR files from its `mods` folder into a Minecraft 26.2 Fabric profile. Copy `config/MouseTweaks.cfg` into that profile's `config` folder to use the included Mouse Tweaks settings.
