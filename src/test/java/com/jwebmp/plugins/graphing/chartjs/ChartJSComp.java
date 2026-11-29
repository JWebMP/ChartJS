package com.jwebmp.plugins.graphing.chartjs;

import com.jwebmp.core.base.angular.client.annotations.angular.*;
import com.jwebmp.core.base.angular.client.services.interfaces.INgComponent;
import com.jwebmp.plugins.graphing.chartjs.data.*;
import com.jwebmp.plugins.graphing.chartjs.dataset.*;

@NgComponent("chart-comp")
public class ChartJSComp extends ChartJS<BarData, BarChart, ChartJSComp> implements INgComponent<ChartJSComp> {
    public ChartJSComp() {
        super("ch");
    }

    @Override
    protected void init() {

        super.init();
    }

    @Override
    public String getType() {
        return "bar";
    }

    @Override
    public io.smallrye.mutiny.Uni<BarChart> getInitialOptions() {
        return io.smallrye.mutiny.Uni.createFrom()
                .item(() -> new BarChart(new BarData()
                        .addLabel("Category 1")
                        .addLabel("Category 2")
                        .addLabel("Category 3")
                        .addDataset(new BarDataset().setLabel("Data Label 1"))));
    }
}
