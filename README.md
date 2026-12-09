# Chart.java

[![Maven Central badge](https://maven-badges.herokuapp.com/maven-central/be.ceau/chart/badge.svg)](https://search.maven.org/artifact/be.ceau/chart)  [![Javadocs](https://javadoc.io/badge/be.ceau/chart.svg)](https://javadoc.io/doc/be.ceau/chart)  [![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://www.apache.org/licenses/LICENSE-2.0.txt)

Chart.java enables integration with the excellent [Chart.js](http://www.chartjs.org/) library from within a Java application.

### Usage example

In Java:

```Java
BarDataset dataset = new BarDataset()
		.setLabel("sample chart")
		.setData(65, 59, 80, 81, 56, 55, 40)
		.addBackgroundColors(Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, Color.ORANGE, Color.GRAY, Color.BLACK)
		.setBorderWidth(2);

BarData data = new BarData()
		.addLabels("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
		.addDataset(dataset);

return new BarChart(data).toJson();
```

In JavaScript:

```JavaScript
var ctx = document.getElementById('canvasId');
new Chart(ctx, json);
```

### Compatibility

This module declares `chart.js` `^4.6.3` and `ng2-charts` `^11.0.0` for the JWebMP Angular build. Chart.js 4 places
legend, title and tooltip configuration under `options.plugins`; the options model mirrors those settings there, and
horizontal bar charts are emitted as `type: "bar"` with `options.indexAxis: "y"`. The scale axis model
(`xAxes` / `yAxes` arrays) still follows the Chart.js 2 shape and should be reviewed before relying on it with Chart.js 4.

### Test
See example charts by running the included unit tests:
```XML
mvn clean compile test
```

### Maven
```XML
<dependency>
	<groupId>com.jwebmp.plugins</groupId>
	<artifactId>chartjs</artifactId>
</dependency>
```
The version is managed by the JWebMP BOM.

### Other resources
The [docs for Chart.js](http://www.chartjs.org/docs/) are a helpful source of info on what's possible and how to achieve it. 

### GnuPG public key
Verify signature files with my [GnuPG public key](https://www.ceau.be/pubkey.gpg).

### License
Chart.java is licensed under [the Apache 2.0 license](https://www.apache.org/licenses/LICENSE-2.0.txt).
