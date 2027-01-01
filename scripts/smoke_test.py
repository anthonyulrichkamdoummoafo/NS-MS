"""End-to-end checks. WRITES TEST DATA: run only against an empty throwaway database.

Setup: start the API on a new database with NSMS_EXCEL_DIR pointing to an empty folder
except for a 'Class 1.xlsx' holding made-up pupils.
Usage: python scripts/smoke_test.py http://localhost:8181 <admin password>
"""
import json, sys, urllib.request, urllib.error

BASE, PASSWORD = sys.argv[1], sys.argv[2]
failures = 0

def call(method, path, body=None, token=None):
    headers = {'Content-Type': 'application/json'}
    if token:
        headers['Authorization'] = 'Bearer ' + token
    req = urllib.request.Request(BASE + path, method=method, headers=headers,
                                 data=None if body is None else json.dumps(body).encode())
    try:
        with urllib.request.urlopen(req) as r:
            status, data = r.status, r.read()
    except urllib.error.HTTPError as e:
        status, data = e.code, e.read()
    try:
        return status, json.loads(data)
    except ValueError:
        return status, data

def check(label, ok):
    global failures
    failures += not ok
    print(('PASS ' if ok else 'FAIL ') + label)

status, login = call('POST', '/api/auth/login', {'username': 'admin', 'password': PASSWORD})
assert status == 200, 'login failed'
T = login['token']
if call('GET', '/api/students', token=T)[1]:
    sys.exit('Refusing to run: this database already has pupils')

year = next(y for y in call('GET', '/api/academic-years', token=T)[1] if y['active'])['id']
cls = next(c for c in call('GET', f'/api/classes?academicYearId={year}', token=T)[1] if c['name'] == 'Class 1')['id']

first = call('POST', '/api/import/excel-pupils', token=T)[1]
second = call('POST', '/api/import/excel-pupils', token=T)[1]
check('import adds pupils', first['imported'] > 0)
check('second import adds nothing', second['imported'] == 0 and second['paymentsCreated' if 'paymentsCreated' in second else 'payments'] == 0)

new = {'firstName': 'Test', 'lastName': 'Pupil', 'academicYearId': year, 'schoolClassId': cls,
       'parents': [{'firstName': 'Test', 'lastName': 'Parent'}]}
pupil = call('POST', '/api/students', new, T)[1]
parent = pupil['parents'][0]
parent_id = parent.get('parentId', parent.get('id'))
edit = {'firstName': 'Edited', 'lastName': 'Pupil',
        'parents': [{'id': parent_id, 'firstName': 'Test', 'lastName': 'Parent'}]}
status, saved = call('PUT', f"/api/students/{pupil['id']}", edit, T)
check('edit pupil keeping the same parent', status == 200 and len(saved['parents']) == 1)

status, saved = call('PUT', f"/api/students/{pupil['id']}", {'firstName': 'Edited', 'lastName': 'Pupil'}, T)
check('edit without parent list keeps parents', status == 200 and len(saved['parents']) == 1)

def edit_parent(pupil_id, **changes):
    body = {'firstName': 'Edited', 'lastName': 'Pupil',
            'parents': [dict({'id': parent_id, 'firstName': 'Test', 'lastName': 'Parent'}, **changes)]}
    return call('PUT', f'/api/students/{pupil_id}', body, T)[1]['parents'][0]

p = edit_parent(pupil['id'], email='new@example.test', phone='600000000')
check('parent email and phone saved from pupil form', p['email'] == 'new@example.test' and p['phone'] == '600000000')
check('contact kept when not sent', edit_parent(pupil['id'])['email'] == 'new@example.test')
check('blank clears contact', edit_parent(pupil['id'], email='')['email'] is None)

sibling = call('POST', '/api/students', dict(new, firstName='Sibling',
               parents=[{'id': parent_id, 'firstName': 'Test', 'lastName': 'Parent'}]), T)[1]
replaced = edit_parent(pupil['id'], firstName='Different', lastName='Person')
kept = call('GET', f"/api/students/{sibling['id']}", token=T)[1]['parents'][0]
check('new name on a shared parent does not rename the sibling\'s parent',
      kept['firstName'] == 'Test' and replaced['firstName'] == 'Different')

account_url = f"/api/accounting/students/{pupil['id']}/account?academicYearId={year}"
line = call('GET', account_url, token=T)[1]['lines'][0]
call('POST', f"/api/accounting/charges?studentId={pupil['id']}&academicYearId={year}"
             f"&feeCategoryId={line['feeCategoryId']}&amount=5000", token=T)
call('POST', '/api/accounting/payments', {'studentId': pupil['id'], 'academicYearId': year,
     'feeCategoryId': line['feeCategoryId'], 'amount': 1000, 'requestKey': 'smoke-' + str(pupil['id'])}, T)
account = call('GET', account_url, token=T)[1]
check('payment counted once across two charges', float(account['totalPaid']) == 1000)
check('pupil with payments cannot be deleted (409)', call('DELETE', f"/api/students/{pupil['id']}", token=T)[0] == 409)

other = call('POST', '/api/students', dict(new, firstName='Other', parents=[]), T)[1]
check('pupil without payments can be deleted', call('DELETE', f"/api/students/{other['id']}", token=T)[0] == 204)

check('no token is rejected', call('GET', '/api/students')[0] == 401)
check('short new password rejected', call('PUT', '/api/profile/password',
      {'currentPassword': PASSWORD, 'newPassword': 'short'}, T)[0] == 400)
check('wrong current password rejected', call('PUT', '/api/profile/password',
      {'currentPassword': 'wrong-password', 'newPassword': 'Another-Passw0rd'}, T)[0] == 400)
check('password change works', call('PUT', '/api/profile/password',
      {'currentPassword': PASSWORD, 'newPassword': 'Another-Passw0rd'}, T)[0] == 204)
check('new password logs in', call('POST', '/api/auth/login',
      {'username': 'admin', 'password': 'Another-Passw0rd'})[0] == 200)

print(f'{failures} failure(s)')
sys.exit(1 if failures else 0)
