update products p set strength_text_ar = v.after
from (values
  ('NEDA-07077','90/50 mg per 5 ml','90/50 مجم/5 مل'),
  ('NEDA-07184','400/25 mg','400/25 مجم'),
  ('NEDA-07189','300/500 mg','300/500 مجم'),
  ('NEDA-09577','200/40 mg/5 ml','200/40 مجم/5 مل'),
  ('NEDA-09719','800/160 mg','800/160 مجم')
) as v(id,en,after)
where p.id::text = v.id and p.strength_text_en = v.en and coalesce(p.strength_text_ar,'') = '';
