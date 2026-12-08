update products p set composition_text_en = v.new_text
from (values
(68789, 'Amoxicillin 400 mg and clavulanic acid 57 mg per 5 ml (as amoxicillin trihydrate and potassium clavulanate).'),
(68850, 'Amoxicillin 875 mg and clavulanic acid 125 mg per tablet (as amoxicillin trihydrate and potassium clavulanate).'),
(68851, 'Amoxicillin 200 mg and clavulanic acid 28.5 mg per 5 ml (as amoxicillin trihydrate and potassium clavulanate).'),
(68852, 'Amoxicillin 400 mg and clavulanic acid 57 mg per 5 ml (as amoxicillin trihydrate and potassium clavulanate).'),
(68876, 'Amoxicillin 875 mg and clavulanic acid 125 mg per tablet (as amoxicillin trihydrate and potassium clavulanate).'),
(68877, 'Amoxicillin 200 mg and clavulanic acid 28.5 mg per 5 ml (as amoxicillin trihydrate and potassium clavulanate).'),
(68890, 'Amoxicillin 125 mg and clavulanic acid 31.25 mg per 5 ml (as amoxicillin trihydrate and potassium clavulanate).'),
(68891, 'Amoxicillin 250 mg and clavulanic acid 125 mg per tablet (as amoxicillin trihydrate and potassium clavulanate).'),
(68899, 'Amoxicillin 875 mg and clavulanic acid 125 mg per tablet (as amoxicillin trihydrate and potassium clavulanate).'),
(68900, 'Amoxicillin 250 mg and clavulanic acid 62.5 mg per 5 ml (as amoxicillin trihydrate and potassium clavulanate).'),
(68901, 'Amoxicillin 250 mg and clavulanic acid 125 mg per tablet (as amoxicillin trihydrate and potassium clavulanate).'),
(68902, 'Amoxicillin 400 mg and clavulanic acid 57 mg per 5 ml (as amoxicillin trihydrate and potassium clavulanate).'),
(68916, 'Amoxicillin 125 mg and clavulanic acid 31.25 mg per 5 ml (as amoxicillin trihydrate and potassium clavulanate).'),
(68917, 'Amoxicillin 250 mg and clavulanic acid 62.5 mg per 5 ml (as amoxicillin trihydrate and potassium clavulanate).'),
(68918, 'Amoxicillin 400 mg and clavulanic acid 57 mg per 5 ml (as amoxicillin trihydrate and potassium clavulanate).'),
(68922, 'Amoxicillin 125 mg and clavulanic acid 31.25 mg per 5 ml (as amoxicillin trihydrate and potassium clavulanate).')
) as v(seq, new_text)
where p.seq::text = v.seq::text
  and p.composition_text_en = 'Amoxicillin 500 mg and clavulanic acid 125 mg per tablet (as amoxicillin trihydrate and potassium clavulanate).';
