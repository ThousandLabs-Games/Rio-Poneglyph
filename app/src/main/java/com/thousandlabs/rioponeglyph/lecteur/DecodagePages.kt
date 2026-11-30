package com.thousandlabs.rioponeglyph.lecteur

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import kotlin.math.sqrt

/**
 * Décodage des planches pour le lecteur : largeur exacte (et non plus divisée par 2 ou 4),
 * réduction filtrée de qualité, et renforcement optionnel des contours.
 */
object DecodagePages {
    /** Au-delà, une planche (bande webtoon très longue) est réduite pour tenir en mémoire et rester affichable. */
    private const val MAX_PIXELS = 16_000_000L

    /**
     * Décode [octets] à la largeur [largeurVoulue] au plus (jamais au-delà de l'original).
     * [nettete] : renforcement des contours, plus marqué quand l'image d'origine est plus étroite que l'écran.
     */
    fun decoder(octets: ByteArray, largeurVoulue: Int, nettete: Boolean): Bitmap? {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(octets, 0, octets.size, limites)
        val w = limites.outWidth
        val h = limites.outHeight
        if (w <= 0 || h <= 0) return null

        // Largeur finale : celle demandée, sans dépasser l'original ni la limite de pixels.
        val maxParPixels = sqrt(MAX_PIXELS.toDouble() * w / h).toInt()
        val cible = minOf(w, largeurVoulue, maxParPixels).coerceAtLeast(1)
        val hauteurCible = (h.toLong() * cible / w).toInt().coerceAtLeast(1)

        // Sous-échantillonnage du décodeur seulement tant qu'il reste au-dessus de la cible (aucune perte de netteté).
        var echantillon = 1
        while (w / (echantillon * 2) >= cible) echantillon *= 2
        val brute = BitmapFactory.decodeByteArray(
            octets, 0, octets.size,
            BitmapFactory.Options().apply {
                inSampleSize = echantillon
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = true
            }
        ) ?: return null

        // Ajustement exact à la largeur cible, avec filtrage (au lieu d'un affichage réduit à la volée).
        val image = if (brute.width > cible + 1) {
            val dest = Bitmap.createBitmap(cible, hauteurCible, Bitmap.Config.ARGB_8888)
            Canvas(dest).drawBitmap(
                brute, null, Rect(0, 0, cible, hauteurCible),
                Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG or Paint.ANTI_ALIAS_FLAG)
            )
            brute.recycle()
            dest
        } else brute

        if (nettete && image.isMutable) {
            // Image d'origine plus étroite que l'affichage : elle sera agrandie, donc on affine davantage.
            val force = if (w < largeurVoulue) 0.85f else 0.45f
            runCatching { renforcer(image, force) }
        }
        return image
    }

    /**
     * Masque flou (unsharp mask) 3 × 3 appliqué ligne par ligne, sur place :
     * pixel + force × (pixel − moyenne des voisins). Peu de mémoire en plus, même pour une longue bande webtoon.
     */
    private fun renforcer(b: Bitmap, force: Float) {
        val w = b.width
        val h = b.height
        if (w < 3 || h < 3) return
        val f = (force * 256).toInt()

        var haut = IntArray(w)
        var courant = IntArray(w)
        var bas = IntArray(w)
        val sortie = IntArray(w)
        // Sommes horizontales (3 pixels) par canal, pour les trois lignes en cours.
        var hHaut = Array(3) { IntArray(w) }
        var hCourant = Array(3) { IntArray(w) }
        var hBas = Array(3) { IntArray(w) }

        fun sommes(ligne: IntArray, s: Array<IntArray>) {
            val r = s[0]; val g = s[1]; val bl = s[2]
            for (x in 0 until w) {
                val a = ligne[if (x > 0) x - 1 else 0]
                val c = ligne[x]
                val d = ligne[if (x < w - 1) x + 1 else w - 1]
                r[x] = ((a shr 16) and 0xFF) + ((c shr 16) and 0xFF) + ((d shr 16) and 0xFF)
                g[x] = ((a shr 8) and 0xFF) + ((c shr 8) and 0xFF) + ((d shr 8) and 0xFF)
                bl[x] = (a and 0xFF) + (c and 0xFF) + (d and 0xFF)
            }
        }

        b.getPixels(courant, 0, w, 0, 0, w, 1)
        courant.copyInto(haut)
        sommes(courant, hCourant)
        for (i in 0 until 3) hCourant[i].copyInto(hHaut[i])

        for (y in 0 until h) {
            if (y + 1 < h) b.getPixels(bas, 0, w, 0, y + 1, w, 1) else courant.copyInto(bas)
            sommes(bas, hBas)
            val r1 = hHaut[0]; val g1 = hHaut[1]; val b1 = hHaut[2]
            val r2 = hCourant[0]; val g2 = hCourant[1]; val b2 = hCourant[2]
            val r3 = hBas[0]; val g3 = hBas[1]; val b3 = hBas[2]
            for (x in 0 until w) {
                val p = courant[x]
                val pr = (p shr 16) and 0xFF
                val pg = (p shr 8) and 0xFF
                val pb = p and 0xFF
                val mr = (r1[x] + r2[x] + r3[x]) / 9
                val mg = (g1[x] + g2[x] + g3[x]) / 9
                val mb = (b1[x] + b2[x] + b3[x]) / 9
                val nr = (pr + ((pr - mr) * f shr 8)).coerceIn(0, 255)
                val ng = (pg + ((pg - mg) * f shr 8)).coerceIn(0, 255)
                val nb = (pb + ((pb - mb) * f shr 8)).coerceIn(0, 255)
                sortie[x] = (p and -0x1000000) or (nr shl 16) or (ng shl 8) or nb
            }
            b.setPixels(sortie, 0, w, 0, y, w, 1)
            // Rotation des lignes : on garde les valeurs d'origine (non affinées) pour le calcul suivant.
            val l = haut; haut = courant; courant = bas; bas = l
            val s = hHaut; hHaut = hCourant; hCourant = hBas; hBas = s
        }
    }
}
