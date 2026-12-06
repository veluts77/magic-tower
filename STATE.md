# Project State

Last updated: after TASK-020 context menu control.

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
- TASK-020-context-menu-control.md

## In Progress

None.

## Next Task

- Остаток Milestone 7 — эффекты, звук, замена placeholder-графики. Отдельной задачи пока нет.

## Known Blockers

None.

## Notes

Управление в комнате мышиное. Клик по интерактивному объекту открывает прямоугольное меню его действий. Если у объекта есть `transition` и домен уже разрешает соответствующий переход или подъём, это действие добавляется в меню объекта: переходы идут через клик по двери или лестнице. Клик по пустому месту комнаты открывает меню действий комнаты. Клик по декоративному объекту ничего не делает. Клик вне меню закрывает его. Выбор пункта выполняет действие и закрывает меню.

Нижняя панель только информационная: прогресс печатей и сообщение о результате. Списка действий и клавиатурных подсказок в ней нет. Высота панели 120 px.

Клавиатурный выбор объектов и действий убран. ESC закрывает меню, если оно открыто, иначе выходит из игры. Подсветки объектов нет.

Сохранение и загрузка без изменений. Файл: `~/tower-game/save.json`. Экран «Продолжить игру» / «Начать заново» по-прежнему на клавишах 1 и 2.
