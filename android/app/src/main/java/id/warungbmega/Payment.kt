package id.warungbmega
data class Line(val id:String,val name:String,val price:Long,val qty:Int)
data class Payment(val total:Long,val received:Long,val change:Long)
fun calculate(lines:List<Line>,method:String,received:Long):Payment {
 require(lines.isNotEmpty() && lines.map{it.id}.distinct().size==lines.size)
 require(method in listOf("Tunai","QRIS","Transfer"))
 var total=0L
 for(l in lines){require(l.price in 1L..1000000000L && l.qty in 1..999);total=Math.addExact(total,Math.multiplyExact(l.price,l.qty.toLong()))}
 val paid=if(method=="Tunai") received else total
 require(paid>=total)
 return Payment(total,paid,paid-total)
}
