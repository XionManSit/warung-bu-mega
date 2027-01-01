package id.warungbmega
import org.junit.Test
import org.junit.Assert.*
class PaymentTest {
 private val lines = listOf(Line("a","Kare",15000,2),Line("b","Teh",5000,1))
 @Test fun cash(){assertEquals(Payment(35000,50000,15000),calculate(lines,"Tunai",50000))}
 @Test fun qris(){assertEquals(Payment(35000,35000,0),calculate(lines,"QRIS",0))}
 @Test fun transfer(){assertEquals(Payment(35000,35000,0),calculate(lines,"Transfer",0))}
 @Test(expected=IllegalArgumentException::class) fun insufficient(){calculate(lines,"Tunai",100)}
 @Test(expected=IllegalArgumentException::class) fun empty(){calculate(emptyList(),"Tunai",0)}
 @Test(expected=IllegalArgumentException::class) fun duplicate(){calculate(listOf(lines[0],lines[0]),"Tunai",100000)}
 @Test(expected=IllegalArgumentException::class) fun zeroPrice(){calculate(listOf(Line("a","Kare",0,1)),"Tunai",100)}
 @Test(expected=IllegalArgumentException::class) fun invalidMethod(){calculate(lines,"Other",100000)}
}
