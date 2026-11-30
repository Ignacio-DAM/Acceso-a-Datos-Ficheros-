<?xml version="1.0" encoding="UTF-8"?>

<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
    <xsl:output method="html" encoding="UTF-8" indent="yes"/>

    <xsl:template match="/excursiones">
        <html>
            <head>
                <title>Excursiones del club</title>
                <style>
                    body { font-family: sans-serif; margin: 2em; }
                    table { border-collapse: collapse; }
                    th, td { border: 1px solid #999; padding: 4px 10px; text-align: left; }
                    th { background: #2E5339; color: white; }
                    .completa { color: #b00020; font-weight: bold; }
                    .pocas { color: #b26a00; font-weight: bold; }
                </style>
            </head>
            <body>
                <h1>Excursiones programadas a fecha <xsl:value-of select="@fecha"/></h1>
                <p><xsl:value-of select="count(excursion)"/> excursiones. En rojo, las completas; en naranja, las que tienen 3 plazas o menos.</p>
                <table>
                    <tr><th>Id</th><th>Excursión</th><th>Zona</th><th>Dificultad</th><th>Distancia</th><th>Plazas libres</th></tr>
                    <xsl:for-each select="excursion">
                        <xsl:sort select="distancia" data-type="number" order="descending"/>
                        <tr>
                            <td><xsl:value-of select="@id"/></td>
                            <td><xsl:value-of select="nombre"/></td>
                            <td><xsl:value-of select="zona"/></td>
                            <td><xsl:value-of select="dificultad"/></td>
                            <td><xsl:value-of select="distancia"/><xsl:text> </xsl:text><xsl:value-of select="distancia/@unidad"/></td>
                            <td>
                                <xsl:choose>
                                    <xsl:when test="plazas = 0">
                                        <xsl:attribute name="class">completa</xsl:attribute>
                                    </xsl:when>
                                    <xsl:when test="plazas &lt;= 3">
                                        <xsl:attribute name="class">pocas</xsl:attribute>
                                    </xsl:when>
                                </xsl:choose>
                                <xsl:value-of select="plazas"/>
                            </td>
                        </tr>
                    </xsl:for-each>
                </table>
            </body>
        </html>
    </xsl:template>
</xsl:stylesheet>
