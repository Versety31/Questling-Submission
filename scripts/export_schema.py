"""Export readable SQLite DDL from Room's checked-in schema; no Android required."""
import json
from pathlib import Path
root=Path(__file__).resolve().parents[1]
data=json.loads((root/'app/schemas/edu.wichita.questling.data.QuestDatabase/1.json').read_text())
out=['-- Generated from Room schema version 1. See QuestDatabase.java for integrity triggers.',
     '-- Calendar validity and length limits are also checked by Validation.java.',
     'PRAGMA foreign_keys = ON;','']
for entity in data['database']['entities']:
    out.append(entity['createSql'].replace('${TABLE_NAME}',entity['tableName'])+';')
    for index in entity['indices']:
        out.append(index['createSql'].replace('${TABLE_NAME}',entity['tableName'])+';')
    out.append('')
conditions={
    'Course':("length(trim(NEW.course_name))=0",'Course name is required'),
    'Tag':("length(trim(NEW.tag_name))=0",'Tag name is required'),
    'Assignment':("length(trim(NEW.title))=0 OR NEW.priority NOT IN ('Low','Medium','High') OR NEW.is_completed NOT IN (0,1) OR length(NEW.due_date)!=10 OR NEW.due_date NOT GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'",'Invalid assignment values')}
for table,(condition,message) in conditions.items():
    for action in ['INSERT','UPDATE']:
        out.append(f"CREATE TRIGGER IF NOT EXISTS validate_{table}_{action}\nBEFORE {action} ON {table}\nWHEN {condition}\nBEGIN SELECT RAISE(ABORT, '{message}'); END;\n")
(root/'docs/schema.sql').write_text('\n'.join(out),encoding='utf-8')
print('Exported docs/schema.sql')
