package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.SectionBDRModel;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.List;

@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class SectionBDRRoot extends AbstractRootModel<SectionBDRModel> {
  public static final String NAME = "AnalyticalObject";

  @XmlElement(name="analyticalObject")
  private List<SectionBDRModel> data;

  public List<SectionBDRModel> getData() {
    return data;
  }

  public void setData(List<SectionBDRModel> data) {
    this.data = data;
  }

}
