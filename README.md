<h1>
  <img src="src/main/resources/assets/mc-progress-manager/icon.png?raw=true" alt="Mod Icon" width="40" align="left">
  &nbsp;&nbsp;mc-progress-manager
</h1>

[![License: MITNC-1.0](https://img.shields.io/badge/License-MITNC--1.0-red.svg)](https://github.com/the-shop/mitnc/blob/main/LICENSE)

A Minecraft Fabric mod to manage the game progression of players in a vanilla environment. This mod
runs **server-side only**.

## Requirements

- **Java** ```25```
- **Minecraft** ```26.4.1```
- **Fabric** ```0.20.1```

## Features

#### Dimension Lock

Use `/mcpm dimlock status` to display the current lock-state of all lockable dimensions. This command requires OP
permissions. Changing the lock-state will not affect players already in that dimension.

- `/mcpm dimlock lock <dimension-name>` locks a given dimension, unless the player is exempt through the operator bypass setting.
- `/mcpm dimlock unlock <dimension-name>` unlocks a given dimension for all players.

#### World Border

Use `/mcpm border` to display the current center and diameter of the world border in the players dimension. This command
requires OP permissions.

- `/mcpm border keyframe add <time> <x> <z> <diameter> [message]` adds a keyframe.
- `/mcpm border keyframe list` displays the keyframes in time order.
- `/mcpm border keyframe remove <time>` removes all keyframes at that time.
- `/mcpm border start` plays the keyframes in the players dimension.
- `/mcpm border start HH:mm` starts the sequence automatically at the next HH:mm in `Europe/Berlin`.
- `/mcpm border stop` cancels a scheduled start or stops the active playback.

## Configuration

The mod configuration is saved in `config/mc-progress-manager.properties`.
Use `/mcpm config reload` to reload the configuration without restarting the server. Config commands require owner-level
permissions. Omit the value to display the current setting, or provide a value to apply and save the change.

#### Debug Mode

Get verbose debug and error logs using `debug=true`. Debug mode is set to `false` by default:

```properties
debug=false
```

- `/mcpm config debug [true|false]` displays or changes the debug mode.

#### Operator Bypass

The `dimensions.allowOps` setting allows server operators to teleport and respawn in locked dimensions. It is disabled
by default:

```properties
dimensions.allowOps=false
```

- `/mcpm config dimensions.allowOps [true|false]` displays or changes the operator bypass setting.

#### Notification Sound

The `notifications.sound` setting controls the sound played for player notifications and broadcasts.
Use a registered Minecraft sound identifier in the format `namespace:path`, or `none` to play no sound:

```properties
# Play specific sound
notifications.sound=minecraft:block.note_block.pling

# Play no sound
notifications.sound=none
```

- `/mcpm config notifications.sound [identifier|none]` displays or changes the notification sound.
