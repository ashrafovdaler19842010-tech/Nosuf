{
  "schemaVersion": 1,
  "id": "nosuf",
  "version": "${version}",
  "name": "OptiCore",
  "environment": "*",
  "entrypoints": {
    "main": [
      "com.example.TemplateMod"
    ],
    "client": [
      "com.example.client.TemplateModClient"
    ]
  },
  "depends": {
    "fabricloader": ">=0.15.0",
    "minecraft": "~26.3",
    "java": ">=21",
    "fabric-api": "*"
  }
}
