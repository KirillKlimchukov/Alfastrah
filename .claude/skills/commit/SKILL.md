# Commit Message Generator

Создавай коммит для всех изменённых tracked-файлов.  
Untracked-файлы не добавляй в коммит.

## Цель

1. Найти все изменённые tracked-файлы:
   - modified
   - deleted
   - renamed

2. Добавить в индекс все tracked-изменения.

3. Не добавлять untracked-файлы.

4. Сформировать commit message по фактическому staged diff.

5. Выполнить commit.

6. Не выполнять push и pull.

---

## Algorithm

### 1. Проверить текущее состояние

Выполнить:
bash
git status --short
Определить:

- tracked-файлы с изменениями;
- untracked-файлы;
- уже staged-файлы.

---

### 2. Добавить в индекс все изменённые tracked-файлы

Выполнить строго:
bash
git add -u
`git add -u` добавляет только tracked-файлы:

- modified;
- deleted;
- renamed.

Untracked-файлы не добавляются.

---

### 3. Проверить staged diff

Выполнить:
bash
git diff --cached --stat
git diff --cached
Если `git diff --cached` пустой, коммит не создавать.

Сообщить:
text
Нет tracked-изменений для коммита.
---

### 4. Проверить историю сообщений

Выполнить:
bash
git log -10 --pretty=format:%s%n%b
Использовать стиль последних сообщений как дополнительный ориентир, но приоритет имеет формат ниже.

---

### 5. Сформировать commit message

Commit message формировать только по staged diff.

Формат:
text
<Имя проекта / модуля>: <Краткий общий смысл изменений>

• <Файл или класс>: <что изменено>
• <Файл или класс>: <что изменено>
Пример:
text
PaymentMethods: Добавлен тест проверки доступности оплаты единого чека без masterContractId

• NoMasterContractIdCommonReceiptTest: добавлен автотест для сценария с null masterContractId
• CommonReceiptController: добавлено управление созданием и изменением единых чеков
• DbMethods: добавлены методы setMasterContractIdToNull и cancelOsagoContract
• SuiteBase: инициализация контроллеров переведена на lazy и добавлен CommonReceiptController
• PaymentMethodsController: удалены избыточные ожидания waitHelper.waitFor
Требования:

- писать на русском;
- без точки в конце заголовка;
- заголовок краткий;
- тело — списком через `•`;
- описывать только изменения из staged diff;
- не упоминать untracked-файлы;
- не придумывать изменения, которых нет в diff.

---

### 6. Перед коммитом показать пользователю

Показать:
text
В коммит войдут tracked-файлы:
<список staged-файлов>

В коммит не войдут untracked-файлы:
<список untracked-файлов или "нет">

Commit message:
<message>
---

### 7. Выполнить commit

Выполнить только так:
bash
git commit -m "$(cat <<'EOF'
<message>
EOF)"
---

### 8. После коммита проверить статус

Выполнить:
bash
git status --short
Показать результат пользователю.

---

## Required commands
bash
git status --short
git add -u
git diff --cached --stat
git diff --cached
git log -10 --pretty=format:%s%n%b
git commit -m "$(cat <<'EOF'
<message>
EOF)"
git status --short
---

## Forbidden commands
bash
git add.
git add --all
git add -A
git add <untracked-file>
git commit -a
git pull
git push
---

## Critical rules

1. Всегда выполнять `git add -u` перед анализом staged diff.
2. Никогда не использовать `git add .`, `git add -A`, `git add --all`.
3. Untracked-файлы никогда не добавлять в коммит.
4. Commit message формировать только после `git add -u`.
5. Commit message формировать только по `git diff --cached`.
6. Не добавлять в commit message футер о том, что коммит сделан в соавторстве с claude
7. Если после `git add -u` staged diff пустой — коммит не создавать.
8. Push и pull не выполнять.