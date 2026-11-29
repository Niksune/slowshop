package simulations

import io.gatling.core.Predef._
import io.gatling.http.Predef._

import scala.concurrent.duration._

class MyFirstSimulation extends Simulation {

  // Définition du protocole HTTP
  val httpProtocol = http
    .baseUrl("http://localhost:8080") // Domaine de base de l'application à tester
    .acceptHeader("application/json") // En tête indiquant que l'on s'attend à recevoir du JSON
                                      // acceptHeader facultatif ici, mais bonne pratique


  // Définition du scénario de test
  val scn = scenario("Fiche puis commande")
    .exec(
      // Donne un nom à la requête
      http("Fiche produit")
        // Requête en GET à l'url http://localhost:8080/api/products/42
        .get("/api/products/42")
        // On vérifie que l'on a bien un retour 200
        .check(status.is(200))
    )
    // Pause de 500 millisecondes
    .pause(500.milliseconds)
    // Définition d'une 2e requête : envoie d'informations en JSON en POST
    .exec(
      http("Creer commande")
        // Commande en POST cette fois
        .post("/api/orders")
        // Le corps de requête
        .body(StringBody("""{"customerId": 42, "items": [{"productId": 12, "quantity": 2}, {"productId": 7, "quantity": 1}]}"""))
        // En JSON
        .asJson
        .check(status.is(201))
    )

  // On lance enfin le scénario (variable scn)
  // En utilisant le protocole HTTP défini (variable httpProtocol)
  // En injectant 5 utilisateurs par seconde pendant 5 secondes
  setUp(
    scn.inject(constantUsersPerSec(5).during(5.seconds))
  ).protocols(httpProtocol)

} // Fin de la classe


