# mc-progress-manager

![Mod Icon](/src/main/resources/assets/mc-progress-manager/icon.png?raw=true "Mod Icon")

A Minecraft Fabric mod to manage the game progression of players in a vanilla environment. This mod
runs **server-side only**.

## Requirements

- **Java** ```25```
- **Minecraft** ```26.3```
- **Fabric** ```19.5```

## Features

#### Dimension Lock

With this mod, you can lock dimensions. Players will not be able to travel to locked dimensions.
Dimensions are unlocked by default. This command requires OP-permissions. Use the command

> /mcpm dimlock status

to poll the current lock-state of all lockable dimensions. Use

> /mcpm dimlock \<lock/unlock\> \<dimension-name\>

to (un-)lock a dimension.

#### World Border

Use `/mcpm border` to display the center and current diameter of the world border in the command source's dimension. This command requires OP permissions.

- `/mcpm border keyframe add <time> <x> <z> <diameter>` adds a keyframe, for example `/mcpm border keyframe add 600s 500 -200 2000`. Time accepts ticks (`t`), seconds (`s`), or Minecraft days (`d`). Each time can have one keyframe.
- `/mcpm border keyframe list` displays the keyframes in time order, with time shown in ticks.

The keyframes are kept in memory and do not affect the world border yet.
