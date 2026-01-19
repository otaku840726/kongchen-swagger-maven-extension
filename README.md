# Swagger Maven Extension

Custom extension for `swagger-maven-plugin` to resolve property placeholders (e.g., `${my.path}`) in API paths using `src/main/resources/application.properties`.

## Usage via JitPack

Add this to your project `pom.xml`:

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>[https://jitpack.io](https://jitpack.io)</url>
    </repository>
</repositories>
````


## Configure the plugin in your pom.xml:

````xml
<plugin>
    <groupId>com.github.kongchen</groupId>
    <artifactId>swagger-maven-plugin</artifactId>
    <version>3.1.8</version>
    <configuration>
        <apiSources>
            <apiSource>
                <swaggerApiReader>com.github.otaku840726.swagger.extension.PropertyResolvingSwaggerReader</swaggerApiReader>
            </apiSource>
        </apiSources>
    </configuration>
    <dependencies>
        <dependency>
            <groupId>com.github.otaku840726</groupId>
            <artifactId>kongchen-swagger-maven-extension</artifactId>
            <version>TAG_VERSION</version>
        </dependency>
    </dependencies>
</plugin>
````

## Running with Environment
````shell
# Default (Loads application.properties):
mvn swagger:generate

# Development Environment (Loads application-dev.properties):
mvn -Denv=dev swagger:generate
````

