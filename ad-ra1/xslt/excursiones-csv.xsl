<?xml version="1.0" encoding="UTF-8"?>

<xsl:stylesheet version="1.0" xmlns:xsl="http://www.w3.org/1999/XSL/Transform">
    <xsl:output method="text" encoding="UTF-8"/>

    <xsl:template match="/excursiones">
        <xsl:text>id;nombre;zona;dificultad;distanciaKm;plazas&#10;</xsl:text>
        <xsl:for-each select="excursion">
            <xsl:value-of select="@id"/><xsl:text>;</xsl:text>
            <xsl:value-of select="normalize-space(nombre)"/><xsl:text>;</xsl:text>
            <xsl:value-of select="normalize-space(zona)"/><xsl:text>;</xsl:text>
            <xsl:value-of select="normalize-space(dificultad)"/><xsl:text>;</xsl:text>
            <xsl:value-of select="distancia"/><xsl:text>;</xsl:text>
            <xsl:value-of select="plazas"/><xsl:text>&#10;</xsl:text>
        </xsl:for-each>
    </xsl:template>
</xsl:stylesheet>
