# Тема — Fabric 1.21.11

A player-skin companion with survival needs, work orders, a personal bed and sleep requirements.

## Requirements
- Minecraft Java Edition 1.21.11
- Fabric Loader 0.18.4 or newer
- Fabric API 0.141.7+1.21.11
- Java 21

## Controls
- **G** — open Tema's status: health, hunger, energy and current state.
- **R** — open orders for Tema.

## Orders from R
- **Добудь дерево** — Tema searches nearby logs, breaks three of them and puts oak logs in your inventory.
- **Добудь еды** — Tema hunts nearby cows, pigs, sheep or chickens and brings meat.
- **Сходи в шахту** — Tema searches nearby underground coal, iron, copper, gold or diamond ore, mines three blocks and gives you the resources.
- **Это твоя кровать** — aim at a bed and choose it for Tema.
- **Покормить** — hold food in your main hand and press the button.
- **Вернись ко мне** — cancel work and return to follow mode.

## Needs and sleep
Hunger and energy each decrease by one point every 360 game ticks. From 100 to zero this is 36,000 ticks (one and a half Minecraft days). When either reaches zero, Tema collapses and loses health over time. Feed him with food in your main hand using `/tema feed`.

When the player goes to sleep, Tema walks to his assigned bed and sleeps there. The night will not be skipped until every sleeping player has Tema asleep in his assigned bed. After the night has passed, his energy returns to full and hunger decreases slightly.

## Other commands
- `/tema wakeup`, `/tema revive` — revive Tema if he has died.
- `/tema bed` — assign the bed you are looking at.
- `/tema feed` — feed Tema using the food in your main hand.
- `/tema task wood`, `/tema task food`, `/tema task mine` — issue work orders.
- `/tema follow` — cancel work and return to follow mode.
- `/tema stop` — stop the current order.
- `/playerdog remove` — remove the companion.

When Tema receives lethal damage, he lies on his side and remains in the world. His body is saved with the world and cannot be damaged or removed by further attacks.
