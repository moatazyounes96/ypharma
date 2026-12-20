# Account edit screen - design reference

Static snapshot of the account-edit screen used to agree the field list with Moa
before any Compose work. Open `account-edit.snapshot.html` in a browser (it is a
self-contained 28 KB page, no scripts or network) at a 390 px wide viewport.

## Blocks, top to bottom

1. Header: back arrow, title `تعديل الحساب`.
2. Avatar card: circular avatar with edit badge, display name, `@username`,
   status chips (verified account, role). Upload row `ارفع صورة من الملفات`
   with the hint `JPG أو PNG أو WebP، حتى 5 ميجابايت`.
3. Role and syndicate card (`الدور والنقابة`): green notice that the account is
   verified and that role and syndicate number can only be changed by support.
   - Role (`الدور`): doctor / pharmacist / dentist / user. Doctor is shown
     locked, pharmacist selected.
   - Syndicate registration number (`رقم القيد بالنقابة`): read-only, lock icon.
   - Grade (`الدرجة`): practitioner / student / retired.
4. Public profile card (`الملف العام`), subtitle says these fields are visible
   to members in the app:
   - Username (`اسم المستخدم`): 6/30 counter, availability note, changeable
     once every 40 days.
   - City or place (`المدينة أو المكان`).
   - Short bio (`نبذة قصيرة`): 0/400 counter.
   - Specialties (`التخصصات`): add chip with placeholder `مثال: أدوية قلب`.
5. Personal data card (`البيانات الشخصية`): Arabic name, English name, phone.
6. Account security card (`أمان الحساب`): email and password rows, each with a
   `تغيير` button.
7. Primary button `حفظ التغييرات`, text action `تجاهل التغييرات`.

## Notes

- Layout is RTL, cards on a light grey page, one card per concern.
- Only the public profile block, the bio and the specialty chips are new
  editable surface; role, syndicate number and grade stay read-only here.
- Nothing in this screen is built yet. The field list is what Moa approves;
  Compose work starts after that.
