# Project State

Last updated: after TASK-019 save and load.

## Completed

- TASK-001-bootstrap-project.md
- TASK-002-restructure-modules.md
- TASK-003-data-loading.md
- TASK-004-screen-and-room-view.md
- TASK-005-domain-state-and-actions.md
- TASK-006-command-panel-and-navigation.md
- TASK-007-object-interaction.md
- TASK-008-spells-and-spell-actions.md
- TASK-009-spirits.md
- TASK-010-artifacts.md
- TASK-011-creatures.md
- TASK-012-mastery-marks-and-floor-progression.md
- TASK-013-mvp-floor.md
- TASK-014-bugfix-chest-and-key.md
- TASK-015-single-sprite-integration-lantern.md
- TASK-016-ui-layout-fix.md
- TASK-017-object-positioning.md
- TASK-018-debug-start-room.md
- TASK-019-save-and-load.md

## In Progress

None.

## Next Task

- Milestone 7 — полировка. Отдельной задачи пока нет.

## Known Blockers

None.

## Notes

Сохранение и загрузка работают. Файл: `~/tower-game/save.json` (libGDX external). Путь пишется в лог при первом успешном сохранении. Если файл есть и читается (версия 1, этаж и комната известны), при запуске показывается экран «Продолжить игру» / «Начать заново». Если файла нет или он повреждён — старт без экрана; повреждение даёт WARNING в лог, игра не падает. Запись автоматическая: смена комнаты, смена этажа, выход. «Начать заново» удаляет файл.

Отладочный запуск в известной комнате (`--room=<room_id>`) не читает и не пишет сохранение. Неизвестная комната — предупреждение и обычный старт, уже с экраном выбора, если сохранение есть.

Объекты позиционируются по явным относительным координатам. Автораскладка и надписи убраны. Нижняя панель 120 px.
MVP Floor готов. UI-иконки, effects, walk sheet пока не в рендере.
