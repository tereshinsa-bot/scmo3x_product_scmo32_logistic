package ru.rightstep.logistic.models.scmo_pdm;

import ru.rightstep.scmo.models.scmo_pdm.RouteRevision;

public class RouteRevision_SSS extends RouteRevision {
  @Override
  public String presentAsSingleString() {
    return this.name;
  }
}
