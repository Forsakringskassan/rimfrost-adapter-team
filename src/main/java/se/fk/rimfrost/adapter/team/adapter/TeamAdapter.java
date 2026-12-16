package se.fk.rimfrost.adapter.team.adapter;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.ServiceUnavailableException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.client.Client;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.glassfish.jersey.apache5.connector.Apache5ConnectorProvider;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.JerseyClientBuilder;
import org.glassfish.jersey.client.proxy.WebResourceFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import se.fk.rimfrost.team.jaxrsspec.controllers.generatedsource.TeamControllerApi;
import se.fk.rimfrost.team.jaxrsspec.controllers.generatedsource.model.GetTeamMembersResponse;
import se.fk.rimfrost.team.jaxrsspec.controllers.generatedsource.model.Idtyp;
import se.fk.rimfrost.team.jaxrsspec.controllers.generatedsource.model.PostIndividTeamRequest;
import se.fk.rimfrost.team.jaxrsspec.controllers.generatedsource.model.PostIndividTeamResponse;

import java.util.UUID;

/**
 * HTTP adapter for the team API, using the Jersey proxy client pattern.
 *
 * <p>Configured via {@code team.api.base-url}.
 */
@ApplicationScoped
public class TeamAdapter
{
   private static final Logger LOGGER = LoggerFactory.getLogger(TeamAdapter.class);

   @ConfigProperty(name = "team.api.base-url")
   String teamBaseUrl;

   private TeamControllerApi teamClient;

   private Client client;

   /**
    * Initialises the Jersey HTTP client and the team API proxy.
    */
   @PostConstruct
   void init()
   {
      ClientConfig clientConfig = new ClientConfig();
      clientConfig.connectorProvider(new Apache5ConnectorProvider());
      clientConfig.register(AdapterObjectMapperProvider.class);
      this.client = JerseyClientBuilder.newClient(clientConfig);
      this.teamClient = WebResourceFactory.newResource(TeamControllerApi.class, client.target(this.teamBaseUrl));
   }

   /**
    * Cleans up the Jersey client on bean destruction.
    */
   @PreDestroy
   void destroy()
   {
      this.teamClient = null;
      if (this.client != null)
      {
         this.client.close();
         this.client = null;
      }
   }

   /**
    * Returns the teams that the given individ belongs to.
    *
    * <p>Calls {@code POST /individ/team} with the identity in the request body
    * ({@code {"individ": {"typId": ..., "varde": ...}}}), so that the identity is
    * never part of the URL.
    *
    * @param typId the identity type (a UUID)
    * @param varde the identity value
    * @return response containing the list of teams
    * @throws TeamException if {@code typId} is not a valid UUID, or if the team service
    *                       returns an error or is unreachable
    */
   public PostIndividTeamResponse getIndividTeam(String typId, String varde) throws TeamException
   {
      var request = new PostIndividTeamRequest().individ(toIdtyp(typId, varde));
      try
      {
         return teamClient.postIndividTeam(request);
      }
      catch (ProcessingException ex)
      {
         var message = "Unexpected error when fetching team for typId=" + typId + ", varde=" + varde;
         LOGGER.error(message, ex);
         throw new TeamException(TeamException.ErrorType.UNEXPECTED_ERROR, message, ex);
      }
      catch (WebApplicationException ex)
      {
         throw toIndividTeamException(ex, typId, varde);
      }
   }

   private static Idtyp toIdtyp(String typId, String varde) throws TeamException
   {
      var message = "Invalid typId when fetching team for typId=" + typId + ", varde=" + varde;
      if (typId == null)
      {
         LOGGER.error(message);
         throw new TeamException(TeamException.ErrorType.BAD_REQUEST, message);
      }
      try
      {
         return new Idtyp().typId(UUID.fromString(typId)).varde(varde);
      }
      catch (IllegalArgumentException ex)
      {
         LOGGER.error(message, ex);
         throw new TeamException(TeamException.ErrorType.BAD_REQUEST, message, ex);
      }
   }

   /**
    * Returns all members of the given team.
    *
    * @param teamId the team's unique ID
    * @return response containing the list of team members
    * @throws TeamException if the team service returns an error or is unreachable
    */
   public GetTeamMembersResponse getTeamIndivider(Integer teamId) throws TeamException
   {
      try
      {
         return teamClient.getTeamIndivider(teamId);
      }
      catch (ProcessingException ex)
      {
         var message = "Unexpected error when fetching individer for teamId=" + teamId;
         LOGGER.error(message, ex);
         throw new TeamException(TeamException.ErrorType.UNEXPECTED_ERROR, message, ex);
      }
      catch (WebApplicationException ex)
      {
         throw toTeamException(ex, teamId);
      }
   }

   private TeamException toTeamException(WebApplicationException ex, Integer teamId)
   {
      return switch (ex.getResponse().getStatus())
      {
         case 404 -> {
            var message = "Team not found for teamId=" + teamId;
            LOGGER.error(message, ex);
            yield new TeamException(TeamException.ErrorType.NOT_FOUND, message, ex);
         }
         case 400 -> {
            var message = "Bad request when fetching individer for teamId=" + teamId;
            LOGGER.error(message, ex);
            yield new TeamException(TeamException.ErrorType.BAD_REQUEST, message, ex);
         }
         case 503 -> {
            var message = "Team service unavailable";
            LOGGER.error(message, ex);
            yield new TeamException(TeamException.ErrorType.SERVICE_UNAVAILABLE, message, ex);
         }
         default -> {
            var message = "Unexpected error when fetching individer for teamId=" + teamId;
            LOGGER.error(message, ex);
            yield new TeamException(TeamException.ErrorType.UNEXPECTED_ERROR, message, ex);
         }
      };
   }

   private TeamException toIndividTeamException(WebApplicationException ex, String typId, String varde)
   {
      return switch (ex.getResponse().getStatus())
      {
         case 404 -> {
            var message = "Individ not found for typId=" + typId + ", varde=" + varde;
            LOGGER.error(message, ex);
            yield new TeamException(TeamException.ErrorType.NOT_FOUND, message, ex);
         }
         case 400 -> {
            var message = "Bad request when fetching team for typId=" + typId + ", varde=" + varde;
            LOGGER.error(message, ex);
            yield new TeamException(TeamException.ErrorType.BAD_REQUEST, message, ex);
         }
         case 503 -> {
            var message = "Team service unavailable";
            LOGGER.error(message, ex);
            yield new TeamException(TeamException.ErrorType.SERVICE_UNAVAILABLE, message, ex);
         }
         default -> {
            var message = "Unexpected error when fetching team for typId=" + typId + ", varde=" + varde;
            LOGGER.error(message, ex);
            yield new TeamException(TeamException.ErrorType.UNEXPECTED_ERROR, message, ex);
         }
      };
   }
}
