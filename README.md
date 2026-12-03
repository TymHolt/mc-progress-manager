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

- `/mcpm border keyframe add <time> <x> <z> <diameter> [message]` adds a keyframe. For example, `/mcpm border keyframe add 600s 500 -200 2000 The border has reached 2000 blocks!` announces the message to all online players when that keyframe is reached. Time accepts ticks (`t`), seconds (`s`), or Minecraft days (`d`). If several keyframes share a time, playback uses the last one added.
- `/mcpm border keyframe list` displays the keyframes in time order, with time shown in ticks and any configured message.
- `/mcpm border keyframe remove <time>` removes all keyframes at that time and reports how many were removed.
- `/mcpm border start` plays the keyframes in the command source's dimension. A keyframe at `0t` applies immediately. Otherwise the current border is the starting point. The center and diameter move linearly between keyframes.
- `/mcpm border start 20:00` starts the sequence automatically at the next 20:00 in `Europe/Berlin`. The start is scheduled for the command source's dimension and uses the keyframes present at that time. A new scheduled start replaces the previous one. Scheduled starts are kept in memory until shutdown.
- `/mcpm border stop` cancels a scheduled start or stops the active playback and holds the border at its current position and size.

Only one playback can run at a time. During playback, `/mcpm border` shows the next keyframe in the active dimension. Changes made during playback take effect the next time it starts.

Keyframes are loaded from `border.keyframes` in `mc-progress-manager.properties` and saved when the server shuts down normally. The property contains one row per keyframe, separated by `\n`. Each row contains the time in ticks, X, Z, diameter, and an optional message, separated by commas. Playback starts manually after a restart.
