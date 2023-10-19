update mdm_classifier set
  system = true
where code = 'PR_CL'
  and system = false
;
