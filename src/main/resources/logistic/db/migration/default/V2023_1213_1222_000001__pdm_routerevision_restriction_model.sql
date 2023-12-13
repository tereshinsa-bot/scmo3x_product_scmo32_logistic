delete from pdm_routerevision_restriction_model rm
where exists (select 1 from pdm_routerevision rr
              join pdm_route r on r.id = rr.route_id
              join mdm_item i on i.id = r.item_id
              join mdm_itemtype it on it.id = i.itemtype_id
              join mdm_status s on s.id = rr.status_id
              where rr.id = rm.routerevision_id
                and it.str_code = 'STANDARD_ROUTES'
                and s.is_stopped = true)
;