package ru.rightstep.logistic.models.scmo_pdm;

import ru.rightstep.scmo.models.scmo_pdm.RouteRevisionLU;

public class RouteRevisionLU_SSS extends RouteRevisionLU {
  @Override
  public String presentAsSingleString() {
    return this.name;
  }
}
