# Adding a language

English is the default language. Norwegian Bokmål is included. All main user-facing
strings are provided as Android string resources.

## 1. Translate the strings

Copy the English resource XML to a new locale-specific directory. For German, for
example:

```bash
mkdir -p app/src/main/res/values-de
cp app/src/main/res/values/strings.xml app/src/main/res/values-de/strings.xml
```

Translate the text inside each `<string>` element. Keep resource keys and format
placeholders (e.g. `%1$s`) unchanged. Keep XML escapes such as `&amp;` valid. The
English file remains the default for any untranslated string.

The folder paths and filename format are intentionally not translated.

## 2. Register the language

Add the new locale to:

```text
app/src/main/res/xml/locales_config.xml
```

For German, add:

```xml
<locale android:name="de"/>
```

## 3. Add the choice in the app

In `app/src/main/java/org/archruud/screenrecords/MainActivity.java`, find the
`language()` method. Add the language name and matching BCP 47 language tag to
the language chooser. The displayed name can be the native language name, such as
Deutsch. Make sure the selected index maps to the correct tag.

## 4. Verify and rebuild

Check that all resource keys and placeholders match the English file. Check how
long translated labels fit on a phone, then rebuild and test the selection:

```bash
bash test.sh
bash installer.sh
```
